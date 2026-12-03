package com.minhduc.careerconnect.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.context.ApplicationEventPublisher;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.minhduc.careerconnect.dto.InterviewRequestForm;
import com.minhduc.careerconnect.exception.BusinessException;
import com.minhduc.careerconnect.exception.ResourceNotFoundException;
import com.minhduc.careerconnect.repository.InterviewRequestRepository;
import com.minhduc.careerconnect.repository.InterviewRequestRepository.Sender;
import com.minhduc.careerconnect.repository.NotificationRepository;
import com.minhduc.careerconnect.service.LocalMailService.InterviewKind;
import com.minhduc.careerconnect.service.LocalMailService.InterviewUpdate;

@Service
public class InterviewRequestService {

    private static final ZoneId INTERVIEW_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private final InterviewRequestRepository requests;
    private final NotificationRepository notifications;
    private final ApplicationEventPublisher events;

    public InterviewRequestService(InterviewRequestRepository requests, NotificationRepository notifications,
                                   ApplicationEventPublisher events) {
        this.requests = requests;
        this.notifications = notifications;
        this.events = events;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void send(String email, long profileId, InterviewRequestForm form) {
        Sender sender = requests.lockSender(email)
                .orElseThrow(() -> new BusinessException("Tài khoản chưa được liên kết với công ty."));
        // Khóa hồ sơ để hai người cùng công ty không thể đồng thời tạo yêu cầu cho cùng ứng viên.
        if (!requests.lockPublicProfile(profileId)) {
            throw new ResourceNotFoundException("Hồ sơ", profileId);
        }
        if (!form.proposedTime().withNano(0).isAfter(LocalDateTime.now(INTERVIEW_ZONE))
                || form.proposedTime().getYear() > 9999) {
            throw new BusinessException("Thời gian đề xuất phải sau thời điểm hiện tại và nằm trong phạm vi hợp lệ.");
        }
        if (requests.hasOpenRequest(sender.companyId(), profileId)) {
            throw new BusinessException("Công ty đã có yêu cầu đang xử lý cho ứng viên này.");
        }
        requests.insert(sender, profileId, form);
        notifications.interviewCreated();
        events.publishEvent(new InterviewUpdate(0, InterviewKind.CREATED));
    }

    @Transactional
    public boolean forward(long id) {
        if (!requests.forward(id)) {
            return false;
        }
        notifications.interviewForwarded(id);
        events.publishEvent(new InterviewUpdate(id, InterviewKind.FORWARDED));
        return true;
    }

    @Transactional
    public boolean respond(long id, String email, String declineReason) {
        if (!requests.respond(id, email, declineReason)) {
            return false;
        }
        notifications.interviewAnswered(id, declineReason == null);
        events.publishEvent(new InterviewUpdate(id, declineReason == null ? InterviewKind.ACCEPTED : InterviewKind.DECLINED));
        return true;
    }
}
