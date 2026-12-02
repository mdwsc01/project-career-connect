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

@Repository
public class NotificationRepository {

    public record Notice(long id, String title, String content, String link, boolean read, LocalDateTime createdAt) {}

    private static final int PAGE_SIZE = 20;
    private static final String OWNED = """
             FROM notifications n JOIN users u ON u.id = n.user_id WHERE u.email = ?
            """;
    private final JdbcTemplate jdbc;

    public NotificationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void profileReviewed(long profileId, boolean approved) {
        jdbc.update("""
                INSERT INTO notifications (user_id, type, title, content, link_url)
                SELECT user_id, ?, ?, ?, '/me/profile' FROM profiles WHERE id = ?
                """, approved ? "PROFILE_APPROVED" : "PROFILE_REJECTED",
                approved ? "Hồ sơ đã được duyệt" : "Hồ sơ bị từ chối",
                approved ? "Hồ sơ của bạn đã được công khai." : "Mở hồ sơ để xem góp ý của quản trị viên.",
                profileId);
    }

    public void interviewCreated() {
        jdbc.update("""
                INSERT INTO notifications (user_id, type, title, content, link_url)
                SELECT id, 'INTERVIEW_CREATED', 'Có yêu cầu phỏng vấn mới',
                       'Mở danh sách để xử lý yêu cầu của đối tác.', '/admin/interviews'
                FROM users WHERE role = 'ADMIN' AND is_locked = FALSE
                """);
    }

    public void interviewForwarded(long interviewId) {
        jdbc.update("""
                INSERT INTO notifications (user_id, type, title, content, link_url)
                SELECT p.user_id, 'INTERVIEW_FORWARDED', 'Bạn có lời mời phỏng vấn mới',
                       'Mở lời mời để xem thời gian đề xuất và phản hồi.', ?
                FROM interview_requests r JOIN profiles p ON p.id = r.profile_id WHERE r.id = ?
                """, "/me/interviews#interview-" + interviewId, interviewId);
    }

    public void interviewAnswered(long interviewId, boolean accepted) {
        jdbc.update("""
                INSERT INTO notifications (user_id, type, title, content, link_url)
                SELECT requested_by, 'INTERVIEW_ANSWERED', ?, ?, ? FROM interview_requests WHERE id = ?
                """, accepted ? "Sinh viên đã chấp nhận lời mời" : "Sinh viên đã từ chối lời mời",
                accepted ? "Mở yêu cầu để xem lịch đã chốt." : "Mở yêu cầu để xem lý do từ chối.",
                "/partner/interviews#interview-" + interviewId, interviewId);
    }

    @Transactional(readOnly = true)
    public Page<Notice> findPage(String email, int requestedPage) {
        long total = jdbc.queryForObject("SELECT COUNT(*)" + OWNED, Long.class, email);
        int lastIndex = (int) Math.min(Integer.MAX_VALUE, Math.max(0, (total - 1) / PAGE_SIZE));
        PageRequest page = PageRequest.of(requestedPage <= 1 ? 0 : Math.min(requestedPage - 1, lastIndex), PAGE_SIZE);
        if (total == 0) {
            return Page.empty(page);
        }
        List<Notice> notices = jdbc.query("""
                SELECT n.id, n.title, n.content, n.link_url, n.is_read, n.created_at
                """ + OWNED + " ORDER BY n.created_at DESC, n.id DESC LIMIT ? OFFSET ?",
                (rs, row) -> new Notice(rs.getLong("id"), rs.getString("title"), rs.getString("content"),
                        rs.getString("link_url"), rs.getBoolean("is_read"),
                        rs.getObject("created_at", LocalDateTime.class)), email, PAGE_SIZE, page.getOffset());
        return new PageImpl<>(notices, page, total);
    }

    @Transactional
    public Optional<String> read(String email, long id) {
        List<String> links = jdbc.queryForList("SELECT n.link_url" + OWNED + " AND n.id = ? FOR UPDATE",
                String.class, email, id);
        if (links.isEmpty()) {
            return Optional.empty();
        }
        jdbc.update("""
                UPDATE notifications SET is_read = TRUE WHERE id = ? AND is_read = FALSE
                """, id);
        return Optional.ofNullable(links.get(0)).or(() -> Optional.of(""));
    }

    public void readAll(String email) {
        jdbc.update("""
                UPDATE notifications n JOIN users u ON u.id = n.user_id
                SET n.is_read = TRUE WHERE u.email = ? AND n.is_read = FALSE
                """, email);
    }
}
