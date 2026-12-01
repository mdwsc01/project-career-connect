package com.minhduc.careerconnect.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.minhduc.careerconnect.dto.CandidateSearch;
import com.minhduc.careerconnect.dto.CandidateSearch.Result;
import com.minhduc.careerconnect.dto.CandidateSearch.SkillRequirement;
import com.minhduc.careerconnect.dto.CandidateSearch.Sort;
import com.minhduc.careerconnect.dto.SkillCategory;

@SpringBootTest
@Transactional
class CandidateSearchRepositoryTest {

    @Autowired
    private CandidateSearchRepository candidates;

    @Autowired
    private JdbcTemplate jdbc;

    private final String marker = "t4e7976-" + UUID.randomUUID();

    @Test
    void filtersPublicCandidatesAndSortsByCompletenessOrUpdateTime() {
        long java = skill("Java");
        long spring = skill("Spring");
        long first = profile("A", "APPROVED", true, "Hà Nội", "2026-11-01 08:00:00");
        long second = profile("B", "APPROVED", true, "Hà Nội", "2026-11-02 08:00:00");
        long lowLevel = profile("C", "APPROVED", true, "Hà Nội", "2026-11-03 08:00:00");
        for (long id : List.of(first, second, lowLevel,
                profile("D", "PENDING", true, "Hà Nội", "2026-11-03 08:00:00"),
                profile("E", "APPROVED", false, "Hà Nội", "2026-11-03 08:00:00"),
                profile("F", "APPROVED", true, "Đà Nẵng", "2026-11-03 08:00:00"))) {
            addSkill(id, java, 4);
            addSkill(id, spring, id == lowLevel ? 1 : 3);
        }
        addSkill(first, skill("SQL"), 2);
        List<SkillRequirement> requirements = List.of(new SkillRequirement(java, 4), new SkillRequirement(spring, 3));

        var byScore = candidates.search(new CandidateSearch(marker, "Hà Nội", requirements, Sort.COMPLETENESS), 1);
        assertEquals(List.of(first, second), byScore.stream().map(Result::id).toList());
        assertEquals(List.of(30, 10), byScore.stream().map(Result::completeness).toList());
        var newest = candidates.search(new CandidateSearch(marker, "Hà Nội", requirements, Sort.UPDATED), 1);
        assertEquals(List.of(second, first), newest.stream().map(Result::id).toList());
    }

    @Test
    void countsMatchesAndReturnsSecondPage() {
        for (int i = 1; i <= 11; i++) {
            profile(Integer.toString(i), "APPROVED", true, "Hà Nội", "2026-11-01 08:00:00");
        }

        var page = candidates.search(new CandidateSearch("Backend " + marker, "", List.of(), Sort.UPDATED), 2);
        assertEquals(11, page.getTotalElements());
        assertEquals(1, page.getNumber());
        assertEquals(List.of(marker + " 1"), page.stream().map(Result::fullName).toList());
    }

    private long profile(String suffix, String status, boolean visible, String workLocation, String updatedAt) {
        String email = marker + "-" + suffix + "@example.com";
        jdbc.update("INSERT INTO users (email, full_name, password_hash, role) VALUES (?, ?, 'test', 'STUDENT')",
                email, marker + " " + suffix);
        jdbc.update("""
                INSERT INTO profiles (user_id, slug, desired_position, desired_work_location, status, is_public, updated_at)
                SELECT id, ?, ?, ?, ?, ?, ? FROM users WHERE email = ?
                """, marker + "-" + suffix, "Backend " + marker, workLocation, status, visible, updatedAt, email);
        return jdbc.queryForObject("SELECT id FROM profiles WHERE slug = ?", Long.class, marker + "-" + suffix);
    }

    private long skill(String label) {
        String name = marker + " " + label;
        jdbc.update("INSERT INTO skills (name, category) VALUES (?, ?)", name, SkillCategory.values()[0].name());
        return jdbc.queryForObject("SELECT id FROM skills WHERE name = ?", Long.class, name);
    }

    private void addSkill(long profile, long skill, int level) {
        jdbc.update("INSERT INTO profile_skills (profile_id, skill_id, level) VALUES (?, ?, ?)", profile, skill, level);
    }
}
