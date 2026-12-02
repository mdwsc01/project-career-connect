package com.minhduc.careerconnect.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.minhduc.careerconnect.dto.InterviewRequestForm;
import com.minhduc.careerconnect.dto.InterviewRequestForm.Mode;

@Repository
public class InterviewRequestRepository {

    public record Recipient(long profileId, String fullName) {
    }

    public record Sender(long userId, long companyId) {
    }

    public record SentRequest(String fullName, String position, Mode mode, LocalDateTime proposedTime,
                              String note, String status) {
        public String statusLabel() {
            return switch (status) {
                case "PENDING" -> "Đang xử lý";
                case "ACCEPTED" -> "Đã chấp nhận";
                case "DECLINED" -> "Đã từ chối";
                case "CANCELLED" -> "Đã hủy";
                default -> status;
            };
        }
    }

    private static final String PUBLIC_RECIPIENT = """
            SELECT p.id, candidate.full_name
            FROM profiles p JOIN users candidate ON candidate.id = p.user_id
            WHERE p.id = ? AND p.status = 'APPROVED' AND p.is_public = TRUE
            """;

    private final JdbcTemplate jdbc;

    public InterviewRequestRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Recipient> recipient(long id) {
        return jdbc.query(PUBLIC_RECIPIENT,
                (rs, row) -> new Recipient(rs.getLong("id"), rs.getString("full_name")), id).stream().findFirst();
    }

    public Optional<Sender> lockSender(String email) {
        return jdbc.query("""
                SELECT id, company_id FROM users
                WHERE email = ? AND role = 'PARTNER' AND company_id IS NOT NULL FOR UPDATE
                """, (rs, row) -> new Sender(rs.getLong("id"), rs.getLong("company_id")), email).stream().findFirst();
    }

    public boolean lockPublicProfile(long id) {
        return !jdbc.queryForList("""
                SELECT id FROM profiles WHERE id = ? AND status = 'APPROVED' AND is_public = TRUE FOR UPDATE
                """, Long.class, id).isEmpty();
    }

    public boolean hasPending(long companyId, long profileId) {
        return !jdbc.queryForList("""
                SELECT id FROM interview_requests WHERE profile_id = ? AND company_id = ? AND status = 'PENDING'
                LIMIT 1
                """, Long.class, profileId, companyId).isEmpty();
    }

    public void insert(Sender sender, long profileId, InterviewRequestForm form) {
        String note = form.note() == null || form.note().isBlank() ? null : form.note().strip();
        jdbc.update("""
                        INSERT INTO interview_requests (company_id, profile_id, requested_by, position_title,
                                                        message, proposed_time, mode)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        """, sender.companyId(), profileId, sender.userId(), form.position().strip(), note,
                form.proposedTime(), form.mode().name());
    }

    public List<SentRequest> sentBy(String email) {
        return jdbc.query("""
                SELECT candidate.full_name, r.position_title, r.mode, r.proposed_time, r.message, r.status
                FROM interview_requests r JOIN users sender ON sender.id = r.requested_by
                JOIN profiles p ON p.id = r.profile_id JOIN users candidate ON candidate.id = p.user_id
                WHERE sender.email = ? AND sender.role = 'PARTNER' AND sender.company_id = r.company_id
                ORDER BY r.created_at DESC, r.id DESC
                """, (rs, row) -> new SentRequest(rs.getString("full_name"), rs.getString("position_title"),
                Mode.valueOf(rs.getString("mode")), rs.getObject("proposed_time", LocalDateTime.class),
                rs.getString("message"), rs.getString("status")), email);
    }
}
