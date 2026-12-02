package com.minhduc.careerconnect.repository;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.minhduc.careerconnect.dto.ProfileStatus;

@Repository
public class AdminDashboardRepository {

    public record Metric(String label, long count) {}

    public record Dashboard(List<Metric> profiles, List<Metric> skills,
                            List<Metric> interviews, List<Metric> registrations) {}

    private static final int REGISTRATION_DAYS = 30;
    private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("dd/MM");
    private static final List<String> INTERVIEW_STATUSES = List.of("PENDING", "FORWARDED", "ACCEPTED", "DECLINED", "CANCELLED");
    private static final List<String> INTERVIEW_LABELS = List.of("Đã gửi", "Đã chuyển", "Đã chấp nhận", "Đã từ chối", "Đã hủy");

    private final JdbcTemplate jdbc;

    public AdminDashboardRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public Dashboard load(LocalDate today) {
        Map<String, Long> profileCounts = statusCounts("SELECT status, COUNT(*) AS total FROM profiles GROUP BY status");
        List<Metric> profiles = Arrays.stream(ProfileStatus.values())
                .map(status -> new Metric(status.getLabel(), profileCounts.getOrDefault(status.name(), 0L)))
                .toList();

        List<Metric> skills = jdbc.query("""
                SELECT s.name, COUNT(*) AS total
                FROM profile_skills ps JOIN skills s ON s.id = ps.skill_id
                GROUP BY s.id, s.name
                ORDER BY total DESC, s.name, s.id
                LIMIT 10
                """, (rs, row) -> new Metric(rs.getString("name"), rs.getLong("total")));

        Map<String, Long> interviewCounts = statusCounts(
                "SELECT status, COUNT(*) AS total FROM interview_requests GROUP BY status");
        List<Metric> interviews = IntStream.range(0, INTERVIEW_STATUSES.size())
                .mapToObj(i -> new Metric(INTERVIEW_LABELS.get(i), interviewCounts.getOrDefault(INTERVIEW_STATUSES.get(i), 0L)))
                .toList();

        LocalDate firstDay = today.minusDays(REGISTRATION_DAYS - 1);
        Map<LocalDate, Long> dailyCounts = new HashMap<>();
        jdbc.query("""
                SELECT DATE(created_at) AS registration_day, COUNT(*) AS total
                FROM users
                WHERE role = 'STUDENT' AND created_at >= ? AND created_at < ?
                GROUP BY DATE(created_at)
                """, rs -> {
                    dailyCounts.put(rs.getObject("registration_day", LocalDate.class), rs.getLong("total"));
                }, firstDay.atStartOfDay(), today.plusDays(1).atStartOfDay());
        List<Metric> registrations = firstDay.datesUntil(today.plusDays(1))
                .map(day -> new Metric(day.format(DAY_LABEL), dailyCounts.getOrDefault(day, 0L)))
                .toList();
        return new Dashboard(profiles, skills, interviews, registrations);
    }

    private Map<String, Long> statusCounts(String sql) {
        Map<String, Long> counts = new HashMap<>();
        jdbc.query(sql, rs -> {
            counts.put(rs.getString("status"), rs.getLong("total"));
        });
        return counts;
    }
}
