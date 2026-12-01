package com.minhduc.careerconnect.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ProfileViewRepository {

    private final JdbcTemplate jdbc;

    public ProfileViewRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public int recordPartnerView(long profileId, String viewerEmail) {
        return jdbc.update("""
                INSERT INTO profile_views (profile_id, viewer_user_id)
                SELECT p.id, u.id
                FROM profiles p JOIN users u ON u.email = ? AND u.role = 'PARTNER'
                WHERE p.id = ? AND p.status = 'APPROVED' AND p.is_public = TRUE
                """, viewerEmail, profileId);
    }

    public long countByProfileId(long profileId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM profile_views WHERE profile_id = ?", Long.class, profileId);
    }
}
