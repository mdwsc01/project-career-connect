package com.minhduc.careerconnect.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.minhduc.careerconnect.dto.InterviewRequestForm;
import com.minhduc.careerconnect.dto.InterviewRequestForm.Mode;
import com.minhduc.careerconnect.exception.BusinessException;
import com.minhduc.careerconnect.repository.InterviewRequestRepository;
import com.minhduc.careerconnect.repository.NotificationRepository;

class InterviewRequestServiceTest {

    private static final long ID = 42;
    private static final String EMAIL = "candidate@example.com";
    private final InterviewRequestRepository requests = mock(InterviewRequestRepository.class);
    private final NotificationRepository notices = mock(NotificationRepository.class);
    private final InterviewRequestService service = new InterviewRequestService(requests, notices,
            mock(org.springframework.context.ApplicationEventPublisher.class));

    @Test
    void accountWithoutCompanyCannotSendOrNotify() {
        var form = new InterviewRequestForm("Developer", Mode.ONLINE, LocalDateTime.of(2090, 1, 1, 10, 0), null);

        assertThrows(BusinessException.class, () -> service.send(EMAIL, ID, form));

        verify(requests).lockSender(EMAIL);
        verifyNoMoreInteractions(requests);
        verifyNoInteractions(notices);
    }

    @Test
    void unsuccessfulForwardDoesNotPublishNotification() {
        assertFalse(service.forward(ID));

        verify(requests).forward(ID);
        verifyNoInteractions(notices);
    }

    @Test
    void successfulDeclinePublishesRejectionAfterResponseIsSaved() {
        when(requests.respond(ID, EMAIL, "Schedule conflict")).thenReturn(true);

        assertTrue(service.respond(ID, EMAIL, "Schedule conflict"));

        var order = inOrder(requests, notices);
        order.verify(requests).respond(ID, EMAIL, "Schedule conflict");
        order.verify(notices).interviewAnswered(ID, false);
    }
}
