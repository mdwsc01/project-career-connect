package com.minhduc.careerconnect.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.minhduc.careerconnect.dto.ProfileCompleteness;
import com.minhduc.careerconnect.dto.ProfileStatus;
import com.minhduc.careerconnect.exception.BusinessException;
import com.minhduc.careerconnect.exception.ResourceNotFoundException;
import com.minhduc.careerconnect.repository.ProfileRepository;
import com.minhduc.careerconnect.repository.ProfileRepository.MyProfile;

/**
 * Sinh viên gửi duyệt và rút công khai hồ sơ (task T4E7973).
 * <p>
 * - Gửi duyệt: Riêng tư / Bị từ chối -> Chờ duyệt. Điều kiện: hoàn thiện từ 60% và có ít nhất 3 kỹ năng.
 * - Rút về Riêng tư: từ Chờ duyệt / Công khai / Bị từ chối, bất kỳ lúc nào.
 * - Chuyển sai thứ tự (vd gửi duyệt khi đang Chờ duyệt) bị chặn bằng BusinessException.
 * <p>
 * Điều kiện luôn được kiểm tra lại ở server từ dữ liệu trong DB, không tin vào việc nút có hiện hay không.
 */
@Service
public class ProfileStatusService {

    public static final int MIN_PERCENT_TO_SUBMIT = 60;
    public static final int MIN_SKILLS_TO_SUBMIT = 3;

    private final ProfileRepository profileRepository;
    private final EducationService educationService;
    private final MySkillService mySkillService;
    private final ProjectService projectService;
    private final CertificateService certificateService;
    private final ProfileCompletenessCalculator completenessCalculator;

    public ProfileStatusService(ProfileRepository profileRepository, EducationService educationService,
                                MySkillService mySkillService, ProjectService projectService,
                                CertificateService certificateService,
                                ProfileCompletenessCalculator completenessCalculator) {
        this.profileRepository = profileRepository;
        this.educationService = educationService;
        this.mySkillService = mySkillService;
        this.projectService = projectService;
        this.certificateService = certificateService;
        this.completenessCalculator = completenessCalculator;
    }

    /**
     * Lý do chưa được gửi duyệt (rỗng = đủ điều kiện). Dùng chung cho trang hồ sơ và khi gửi.
     */
    public static List<String> submitBlockers(int percent, int skillCount) {
        List<String> reasons = new ArrayList<>();
        if (percent < MIN_PERCENT_TO_SUBMIT) {
            reasons.add("Hồ sơ mới hoàn thiện " + percent + "%, cần từ " + MIN_PERCENT_TO_SUBMIT + "%.");
        }
        if (skillCount < MIN_SKILLS_TO_SUBMIT) {
            reasons.add("Cần ít nhất " + MIN_SKILLS_TO_SUBMIT + " kỹ năng (hiện có " + skillCount + ").");
        }
        return reasons;
    }

    @Transactional
    public void submit(String ownerEmail) {
        MyProfile profile = getMyProfile(ownerEmail);
        ProfileStatus current = profile.statusEnum();
        if (!current.canSubmit()) {
            throw new BusinessException(switch (current) {
                case PENDING -> "Hồ sơ đang chờ duyệt, không cần gửi lại.";
                case APPROVED -> "Hồ sơ đã được duyệt và đang công khai.";
                default -> blockedMessage(current, ProfileStatus.PENDING);
            });
        }

        int skillCount = mySkillService.getMySkills(ownerEmail).size();
        ProfileCompleteness completeness = completenessCalculator.calculate(new ProfileCompletenessCalculator.Input(
                profile.hasAvatar(), profile.desiredPosition(), profile.desiredWorkLocation(), profile.phone(),
                profile.dateOfBirth(), profile.summary(), educationService.getMyEducations(ownerEmail).size(),
                skillCount, projectService.getMyProjects(ownerEmail).size(),
                certificateService.getMyCertificates(ownerEmail).size()));

        List<String> blockers = submitBlockers(completeness.percent(), skillCount);
        if (!blockers.isEmpty()) {
            throw new BusinessException("Chưa thể gửi duyệt: " + String.join(" ", blockers));
        }
        changeStatus(profile, current, ProfileStatus.PENDING);
    }

    @Transactional
    public void withdraw(String ownerEmail) {
        MyProfile profile = getMyProfile(ownerEmail);
        ProfileStatus current = profile.statusEnum();
        if (!current.canWithdraw()) {
            throw new BusinessException("Hồ sơ đã ở trạng thái Riêng tư.");
        }
        changeStatus(profile, current, ProfileStatus.DRAFT);
    }

    private void changeStatus(MyProfile profile, ProfileStatus from, ProfileStatus to) {
        if (!from.canTransitionTo(to)) { // chốt chặn cuối, phòng gọi sai từ chỗ khác
            throw new BusinessException(blockedMessage(from, to));
        }
        int updated = profileRepository.updateStatus(profile.profileId(), from, to);
        if (updated == 0) { // trạng thái đã bị đổi ở tab khác hoặc admin vừa duyệt
            throw new BusinessException("Trạng thái hồ sơ vừa thay đổi. Vui lòng tải lại trang và thử lại.");
        }
    }

    private static String blockedMessage(ProfileStatus from, ProfileStatus to) {
        return "Không thể chuyển hồ sơ từ \"" + from.getLabel() + "\" sang \"" + to.getLabel() + "\".";
    }

    private MyProfile getMyProfile(String ownerEmail) {
        return profileRepository.findByOwnerEmail(ownerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ của bạn"));
    }
}
