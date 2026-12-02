package com.minhduc.careerconnect.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ShortlistRepository {

    public record Entry(long profileId, String fullName, boolean publicProfile, String note, LocalDateTime createdAt) {}

    private static final int PAGE_SIZE = 10;
    private static final String COMPANY_ENTRIES = """
             FROM shortlists s JOIN users partner ON partner.company_id = s.company_id
                  AND partner.email = ? AND partner.role = 'PARTNER'
            """;

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public ShortlistRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = new NamedParameterJdbcTemplate(jdbc);
    }

    public Set<Long> savedIds(String email, List<Long> profileIds) {
        if (profileIds.isEmpty()) {
            return Set.of();
        }
        return Set.copyOf(namedJdbc.queryForList("""
                SELECT s.profile_id FROM shortlists s
                JOIN users partner ON partner.company_id = s.company_id
                WHERE partner.email = :email AND partner.role = 'PARTNER' AND s.profile_id IN (:ids)
                """, Map.of("email", email, "ids", profileIds), Long.class));
    }

    @Transactional(readOnly = true)
    public Page<Entry> findPage(String email, int requestedPage) {
        long total = jdbc.queryForObject("SELECT COUNT(*)" + COMPANY_ENTRIES, Long.class, email);
        int lastPageIndex = (int) Math.min(Integer.MAX_VALUE, Math.max(0, (total - 1) / PAGE_SIZE));
        PageRequest page = PageRequest.of(requestedPage <= 1 ? 0 : Math.min(requestedPage - 1, lastPageIndex), PAGE_SIZE);
        if (total == 0) {
            return Page.empty(page);
        }
        List<Entry> entries = jdbc.query("""
                SELECT s.profile_id, s.note, s.created_at,
                       (p.status = 'APPROVED' AND p.is_public = TRUE) AS public_profile,
                       CASE WHEN p.status = 'APPROVED' AND p.is_public = TRUE THEN owner.full_name END AS full_name
                """ + COMPANY_ENTRIES + """
                JOIN profiles p ON p.id = s.profile_id JOIN users owner ON owner.id = p.user_id
                ORDER BY s.created_at DESC, s.id DESC LIMIT ? OFFSET ?
                """, (rs, row) -> new Entry(rs.getLong("profile_id"), rs.getString("full_name"),
                rs.getBoolean("public_profile"), rs.getString("note"), rs.getObject("created_at", LocalDateTime.class)),
                email, PAGE_SIZE, page.getOffset());
        return new PageImpl<>(entries, page, total);
    }

    public int add(String email, long profileId, String note) {
        return jdbc.update("""
                INSERT INTO shortlists (company_id, profile_id, created_by, note)
                SELECT partner.company_id, p.id, partner.id, ?
                FROM users partner JOIN profiles p ON p.id = ?
                WHERE partner.email = ? AND partner.role = 'PARTNER' AND partner.company_id IS NOT NULL
                      AND p.status = 'APPROVED' AND p.is_public = TRUE
                """, note, profileId, email);
    }

    public int updateNote(String email, long profileId, String note) {
        return jdbc.update("""
                UPDATE shortlists s JOIN users partner ON partner.company_id = s.company_id
                SET s.note = ?
                WHERE partner.email = ? AND partner.role = 'PARTNER' AND s.profile_id = ?
                """, note, email, profileId);
    }

    public int remove(String email, long profileId) {
        return jdbc.update("""
                DELETE s FROM shortlists s JOIN users partner ON partner.company_id = s.company_id
                WHERE partner.email = ? AND partner.role = 'PARTNER' AND s.profile_id = ?
                """, email, profileId);
    }
}
