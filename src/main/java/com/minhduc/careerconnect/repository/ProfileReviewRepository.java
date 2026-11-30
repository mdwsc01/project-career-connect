package com.minhduc.careerconnect.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Lịch sử duyệt hồ sơ (bảng profile_reviews). Admin ghi ở task duyệt hồ sơ; ở đây chỉ đọc.
 */
@Repository
public class ProfileReviewRepository {

    private final JdbcTemplate jdbcTemplate;

    public ProfileReviewRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Nhận xét của lần từ chối gần nhất, để sinh viên biết cần sửa gì (task T4E7973).
     */
    public Optional<String> findLatestRejectComment(long profileId) {
        List<String> rows = jdbcTemplate.queryForList(
                "SELECT comment FROM profile_reviews WHERE profile_id = ? AND result IN ('REJECTED', 'NEEDS_CHANGES') "
                        + "ORDER BY created_at DESC, id DESC LIMIT 1",
                String.class, profileId);
        return rows.stream().findFirst().filter(c -> c != null && !c.isBlank());
    }
}
