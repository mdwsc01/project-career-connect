package com.minhduc.careerconnect.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.minhduc.careerconnect.dto.ProfileStatus;
import com.minhduc.careerconnect.exception.BusinessException;
import com.minhduc.careerconnect.repository.ProfileRepository;
import com.minhduc.careerconnect.repository.NotificationRepository;
import com.minhduc.careerconnect.repository.ProfileReviewRepository;

@Service
public class AdminProfileReviewService {

    public static final int MAX_REASON_LENGTH = 1000;

    private final ProfileRepository profiles;
    private final ProfileReviewRepository reviews;
    private final NotificationRepository notifications;

    public AdminProfileReviewService(ProfileRepository profiles, ProfileReviewRepository reviews,
                                     NotificationRepository notifications) {
        this.profiles = profiles;
        this.reviews = reviews;
        this.notifications = notifications;
    }

    @Transactional
    public void approve(long profileId, String reviewerEmail) {
        decide(profileId, reviewerEmail, ProfileStatus.APPROVED, null);
    }

    @Transactional
    public void reject(long profileId, String reviewerEmail, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BusinessException("Vui lòng nhập lý do từ chối.");
        }
        String comment = reason.strip();
        if (comment.length() > MAX_REASON_LENGTH) {
            throw new BusinessException("Lý do từ chối tối đa " + MAX_REASON_LENGTH + " ký tự.");
        }
        decide(profileId, reviewerEmail, ProfileStatus.REJECTED, comment);
    }

    private void decide(long profileId, String reviewerEmail, ProfileStatus result, String comment) {
        if (profiles.updateStatus(profileId, ProfileStatus.PENDING, result) != 1) {
            throw new BusinessException("Hồ sơ không còn chờ duyệt. Vui lòng kiểm tra trạng thái hiện tại.");
        }
        if (reviews.addReview(profileId, reviewerEmail, result, comment) != 1) {
            throw new BusinessException("Không tìm thấy tài khoản quản trị viên để ghi lịch sử duyệt.");
        }
        notifications.profileReviewed(profileId, result == ProfileStatus.APPROVED);
    }
}
