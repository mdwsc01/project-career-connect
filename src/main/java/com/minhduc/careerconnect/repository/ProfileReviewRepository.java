package com.minhduc.careerconnect.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.minhduc.careerconnect.dto.ProfileStatus;

@Repository
public class ProfileReviewRepository {

    public record PendingProfile(long id, String fullName, String email, String desiredPosition) {
    }

    public record Review(String reviewerName, String reviewerEmail, LocalDateTime createdAt,
                         String result, String comment) {
        public String resultLabel() {
            return "NEEDS_CHANGES".equals(result) ? "Cần bổ sung" : ProfileStatus.from(result).getLabel();
        }
    }

    private final JdbcTemplate jdbcTemplate;

    public ProfileReviewRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public Page<PendingProfile> findPending(PageRequest request) {
        long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM profiles WHERE status = 'PENDING'", Long.class);
        List<PendingProfile> rows = jdbcTemplate.query(
                """
                        SELECT p.id, u.full_name, u.email, p.desired_position
                        FROM profiles p JOIN users u ON u.id = p.user_id
                        WHERE p.status = 'PENDING'
                        ORDER BY p.updated_at, p.id
                        LIMIT ? OFFSET ?
                        """,
                (rs, i) -> new PendingProfile(rs.getLong("id"), rs.getString("full_name"),
                        rs.getString("email"), rs.getString("desired_position")),
                request.getPageSize(), request.getOffset());
        return new PageImpl<>(rows, request, total);
    }

    public List<Review> findHistory(long profileId) {
        return jdbcTemplate.query(
                """
                        SELECT u.full_name, u.email, r.created_at, r.result, r.comment
                        FROM profile_reviews r JOIN users u ON u.id = r.reviewer_id
                        WHERE r.profile_id = ?
                        ORDER BY r.created_at DESC, r.id DESC
                        """,
                (rs, i) -> new Review(rs.getString("full_name"), rs.getString("email"),
                        rs.getObject("created_at", LocalDateTime.class),
                        rs.getString("result"), rs.getString("comment")),
                profileId);
    }

    public int addReview(long profileId, String reviewerEmail, ProfileStatus result, String comment) {
        return jdbcTemplate.update(
                """
                        INSERT INTO profile_reviews (profile_id, reviewer_id, result, comment)
                        SELECT ?, id, ?, ? FROM users WHERE email = ? AND role = 'ADMIN'
                        """,
                profileId, result.name(), comment, reviewerEmail);
    }

    /**
     * Nhận xét của lần từ chối gần nhất, để sinh viên biết cần sửa gì (task T4E7973).
     */
    public Optional<String> findLatestRejectComment(long profileId) {
        List<String> rows = jdbcTemplate.queryForList(
                "SELECT comment FROM profile_reviews WHERE profile_id = ? AND result IN ('REJECTED', 'NEEDS_CHANGES') "
                        + "ORDER BY created_at DESC, id DESC LIMIT 1",
                String.class, profileId);
        return rows.isEmpty() ? Optional.empty() : Optional.ofNullable(rows.get(0)).filter(c -> !c.isBlank());
    }
}
