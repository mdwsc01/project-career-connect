package com.minhduc.careerconnect.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import jakarta.mail.MessagingException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

@Service
public class LocalMailService {

    public record PasswordReset(String email, String code, int validMinutes) {}

    public enum InterviewKind { CREATED, FORWARDED, ACCEPTED, DECLINED }

    public record InterviewUpdate(long requestId, InterviewKind kind) {}

    private static final Logger log = LoggerFactory.getLogger(LocalMailService.class);
    private final JavaMailSender mail;
    private final SpringTemplateEngine templates;
    private final JdbcTemplate jdbc;
    private final String from;

    public LocalMailService(JavaMailSender mail, SpringTemplateEngine templates, JdbcTemplate jdbc,
                            @Value("${app.mail.from}") String from) {
        this.mail = mail;
        this.templates = templates;
        this.jdbc = jdbc;
        this.from = from;
    }

    @Async
    @TransactionalEventListener
    public void sendPasswordReset(PasswordReset event) {
        send(event.email(), "Mã đặt lại mật khẩu Career Connect", "mail/password-reset",
                Map.of("code", event.code(), "validMinutes", event.validMinutes()));
    }

    @Async
    @TransactionalEventListener
    public void sendInterviewUpdate(InterviewUpdate event) {
        try {
            String subject = switch (event.kind()) {
                case CREATED -> "Có yêu cầu phỏng vấn mới";
                case FORWARDED -> "Bạn có lời mời phỏng vấn mới";
                case ACCEPTED -> "Sinh viên đã chấp nhận lời mời";
                case DECLINED -> "Sinh viên đã từ chối lời mời";
            };
            String instruction = switch (event.kind()) {
                case CREATED -> "Mở trang Xử lý phỏng vấn để xem yêu cầu mới.";
                case FORWARDED -> "Mở trang Lời mời phỏng vấn để xem lịch đề xuất và phản hồi.";
                case ACCEPTED -> "Mở trang Yêu cầu phỏng vấn để xem lịch đã chốt.";
                case DECLINED -> "Mở trang Yêu cầu phỏng vấn để xem lý do từ chối.";
            };
            for (String recipient : recipients(event)) {
                send(recipient, subject, "mail/interview-update", Map.of("title", subject, "instruction", instruction));
            }
        } catch (RuntimeException exception) {
            log.warn("Không thể chuẩn bị thư phỏng vấn ({}).", exception.getClass().getSimpleName());
        }
    }

    private List<String> recipients(InterviewUpdate event) {
        if (event.kind() == InterviewKind.CREATED) {
            return jdbc.queryForList("SELECT email FROM users WHERE role = 'ADMIN' AND is_locked = FALSE", String.class);
        }
        return jdbc.queryForList("""
                SELECT u.email FROM interview_requests r JOIN profiles p ON p.id = r.profile_id
                JOIN users u ON u.id = CASE WHEN ? THEN p.user_id ELSE r.requested_by END
                WHERE r.id = ?
                """, String.class, event.kind() == InterviewKind.FORWARDED, event.requestId());
    }

    private void send(String recipient, String subject, String template, Map<String, Object> variables) {
        try {
            String html = templates.process(template, new Context(Locale.forLanguageTag("vi"), variables));
            var message = mail.createMimeMessage();
            var helper = new MimeMessageHelper(message, StandardCharsets.UTF_8.name());
            helper.setFrom(from);
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(html, true);
            mail.send(message);
        } catch (MessagingException | RuntimeException exception) {
            log.warn("Không gửi được thư {} ({}).", template, exception.getClass().getSimpleName());
        }
    }
}
