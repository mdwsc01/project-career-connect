package com.minhduc.careerconnect.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.minhduc.careerconnect.dto.ProfileStatus;
import com.minhduc.careerconnect.exception.BusinessException;
import com.minhduc.careerconnect.repository.NotificationRepository;
import com.minhduc.careerconnect.repository.ProfileRepository;
import com.minhduc.careerconnect.repository.ProfileReviewRepository;

class AdminProfileReviewServiceTest {

    private static final long ID = 42;
    private static final String ADMIN = "admin@example.com";
    private final ProfileRepository profiles = mock(ProfileRepository.class);
    private final ProfileReviewRepository reviews = mock(ProfileReviewRepository.class);
    private final NotificationRepository notices = mock(NotificationRepository.class);
    private final AdminProfileReviewService service = new AdminProfileReviewService(profiles, reviews, notices);

    @Test
    void rejectAtMaximumLengthWritesReviewBeforeNotification() {
        String reason = "a".repeat(AdminProfileReviewService.MAX_REASON_LENGTH);
        when(profiles.updateStatus(ID, ProfileStatus.PENDING, ProfileStatus.REJECTED)).thenReturn(1);
        when(reviews.addReview(ID, ADMIN, ProfileStatus.REJECTED, reason)).thenReturn(1);

        service.reject(ID, ADMIN, reason);

        var order = inOrder(profiles, reviews, notices);
        order.verify(profiles).updateStatus(ID, ProfileStatus.PENDING, ProfileStatus.REJECTED);
        order.verify(reviews).addReview(ID, ADMIN, ProfileStatus.REJECTED, reason);
        order.verify(notices).profileReviewed(ID, false);
    }

    @Test
    void oversizedRejectionReasonDoesNotReachDatabase() {
        String reason = "a".repeat(AdminProfileReviewService.MAX_REASON_LENGTH + 1);

        assertThrows(BusinessException.class, () -> service.reject(ID, ADMIN, reason));

        verifyNoInteractions(profiles, reviews, notices);
    }

    @Test
    void missingReviewerHistoryPreventsApprovalNotification() {
        when(profiles.updateStatus(ID, ProfileStatus.PENDING, ProfileStatus.APPROVED)).thenReturn(1);
        when(reviews.addReview(ID, ADMIN, ProfileStatus.APPROVED, null)).thenReturn(0);

        assertThrows(BusinessException.class, () -> service.approve(ID, ADMIN));

        verifyNoInteractions(notices);
    }
}
