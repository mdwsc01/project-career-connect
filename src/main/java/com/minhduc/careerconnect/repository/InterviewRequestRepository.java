package com.minhduc.careerconnect.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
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

    public record Interview(long id, String fullName, String companyName, String position, Mode mode,
                            LocalDateTime proposedTime, String note, String status, String declineReason) {
        public String statusLabel() {
            return switch (status) {
                case "PENDING" -> "Đã gửi";
                case "FORWARDED" -> "Đã chuyển";
                case "ACCEPTED" -> "Đã chấp nhận";
                case "DECLINED" -> "Đã từ chối";
                case "CANCELLED" -> "Đã hủy";
                default -> status;
            };
        }

        public boolean canCancel() {
            return List.of("PENDING", "FORWARDED", "ACCEPTED").contains(status);
        }
    }

    private static final String PUBLIC_RECIPIENT = """
            SELECT p.id, candidate.full_name
            FROM profiles p JOIN users candidate ON candidate.id = p.user_id
            WHERE p.id = ? AND p.status = 'APPROVED' AND p.is_public = TRUE
            """;
    private static final String LIST = """
            SELECT r.id, candidate.full_name, c.name AS company_name, r.position_title,
                   r.mode, r.proposed_time, r.message, r.status, r.decline_reason
            FROM interview_requests r
            JOIN companies c ON c.id = r.company_id
            JOIN profiles p ON p.id = r.profile_id
            JOIN users candidate ON candidate.id = p.user_id
            """;
    private static final String NEWEST_FIRST = " ORDER BY r.created_at DESC, r.id DESC";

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

    public boolean hasOpenRequest(long companyId, long profileId) {
        return !jdbc.queryForList("""
                SELECT id FROM interview_requests
                WHERE profile_id = ? AND company_id = ? AND status IN ('PENDING', 'FORWARDED')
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

    public List<Interview> sentBy(String email) {
        return jdbc.query(LIST + """
                JOIN users sender ON sender.id = r.requested_by
                WHERE sender.email = ? AND sender.role = 'PARTNER' AND sender.company_id = r.company_id
                """ + NEWEST_FIRST, this::map, email);
    }

    public List<Interview> forAdmin() {
        return jdbc.query(LIST + NEWEST_FIRST, this::map);
    }

    public List<Interview> forStudent(String email) {
        return jdbc.query(LIST + """
                WHERE candidate.email = ? AND candidate.role = 'STUDENT'
                  AND (r.forwarded_at IS NOT NULL OR r.status IN ('FORWARDED', 'ACCEPTED', 'DECLINED'))
                """ + NEWEST_FIRST, this::map, email);
    }

    public boolean forward(long id) {
        return jdbc.update("""
                UPDATE interview_requests SET status = 'FORWARDED', forwarded_at = CURRENT_TIMESTAMP
                WHERE id = ? AND status = 'PENDING'
                """, id) == 1;
    }

    public boolean cancel(long id) {
        return jdbc.update("""
                UPDATE interview_requests SET status = 'CANCELLED'
                WHERE id = ? AND status IN ('PENDING', 'FORWARDED', 'ACCEPTED')
                """, id) == 1;
    }

    public boolean respond(long id, String email, String declineReason) {
        String result = declineReason == null ? "ACCEPTED" : "DECLINED";
        return jdbc.update("""
                UPDATE interview_requests r
                JOIN profiles p ON p.id = r.profile_id JOIN users candidate ON candidate.id = p.user_id
                SET r.status = ?, r.responded_at = CURRENT_TIMESTAMP, r.decline_reason = ?
                WHERE r.id = ? AND r.status = 'FORWARDED' AND candidate.email = ? AND candidate.role = 'STUDENT'
                """, result, declineReason, id, email) == 1;
    }

    private Interview map(ResultSet rs, int row) throws SQLException {
        return new Interview(rs.getLong("id"), rs.getString("full_name"), rs.getString("company_name"),
                rs.getString("position_title"),
                Mode.valueOf(rs.getString("mode")), rs.getObject("proposed_time", LocalDateTime.class),
                rs.getString("message"), rs.getString("status"), rs.getString("decline_reason"));
    }
}
