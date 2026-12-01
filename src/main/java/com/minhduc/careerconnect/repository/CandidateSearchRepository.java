package com.minhduc.careerconnect.repository;

import static com.minhduc.careerconnect.service.ProfileCompletenessCalculator.MIN_SKILLS;
import static com.minhduc.careerconnect.service.ProfileCompletenessCalculator.MIN_SUMMARY_LENGTH;
import static com.minhduc.careerconnect.service.ProfileCompletenessCalculator.W_AVATAR;
import static com.minhduc.careerconnect.service.ProfileCompletenessCalculator.W_CAREER_GOAL;
import static com.minhduc.careerconnect.service.ProfileCompletenessCalculator.W_CERTIFICATES;
import static com.minhduc.careerconnect.service.ProfileCompletenessCalculator.W_EDUCATION;
import static com.minhduc.careerconnect.service.ProfileCompletenessCalculator.W_PERSONAL;
import static com.minhduc.careerconnect.service.ProfileCompletenessCalculator.W_PROJECTS;
import static com.minhduc.careerconnect.service.ProfileCompletenessCalculator.W_SKILLS;
import static com.minhduc.careerconnect.service.ProfileCompletenessCalculator.W_SUMMARY;

import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.persistence.EntityManager;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.minhduc.careerconnect.dto.CandidateSearch;
import com.minhduc.careerconnect.dto.CandidateSearch.Result;
import com.minhduc.careerconnect.dto.CandidateSearch.SkillRequirement;
import com.minhduc.careerconnect.dto.CandidateSearch.Sort;

@Repository
public class CandidateSearchRepository {

    private static final int PAGE_SIZE = 10;
    private static final String PUBLIC_PROFILES =
            " from ProfileEntity p join p.user u where p.status = 'APPROVED' and p.isPublic = true";

    // Dùng cùng ngưỡng và trọng số với trang Hồ sơ của tôi.
    private static final String COMPLETENESS = """
            (case when length(trim(p.avatarFile)) > 0 then %d else 0 end
             + case when length(trim(p.desiredPosition)) > 0 and length(trim(p.desiredWorkLocation)) > 0
                    then %d else 0 end
             + case when p.dateOfBirth is not null and length(trim(p.phone)) > 0 then %d else 0 end
             + case when length(trim(p.summary)) >= %d then %d else 0 end
             + case when size(p.educations) > 0 then %d else 0 end
             + case when size(p.skills) >= %d then %d else 0 end
             + case when size(p.projects) > 0 then %d else 0 end
             + case when size(p.certificates) > 0 then %d else 0 end)
            """.formatted(W_AVATAR, W_CAREER_GOAL, W_PERSONAL, MIN_SUMMARY_LENGTH, W_SUMMARY, W_EDUCATION,
            MIN_SKILLS, W_SKILLS, W_PROJECTS, W_CERTIFICATES).strip();

    private final EntityManager entityManager;

    public CandidateSearchRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public Page<Result> search(CandidateSearch filter, int requestedPage) {
        StringBuilder from = new StringBuilder(PUBLIC_PROFILES);
        Map<String, Object> params = new LinkedHashMap<>();
        if (!filter.keyword().isEmpty()) {
            from.append(" and (lower(u.fullName) like lower(:keyword) escape '!'"
                    + " or lower(p.desiredPosition) like lower(:keyword) escape '!')");
            params.put("keyword", containsPattern(filter.keyword()));
        }
        if (!filter.workLocation().isEmpty()) {
            from.append(" and lower(p.desiredWorkLocation) like lower(:workLocation) escape '!'");
            params.put("workLocation", containsPattern(filter.workLocation()));
        }
        for (int i = 0; i < filter.skills().size(); i++) {
            SkillRequirement skill = filter.skills().get(i);
            from.append("""
                     and exists (select ps.id from ProfileSkillEntity ps where ps.profile = p
                                 and ps.skill.id = :skill%d and ps.level >= :level%d)
                    """.formatted(i, i));
            params.put("skill" + i, skill.skillId());
            params.put("level" + i, skill.minimumLevel());
        }

        var countQuery = entityManager.createQuery("select count(p.id)" + from, Long.class);
        params.forEach(countQuery::setParameter);
        long total = countQuery.getSingleResult();
        int lastPage = (int) Math.min(Integer.MAX_VALUE / PAGE_SIZE, Math.max(0, (total - 1) / PAGE_SIZE));
        int pageIndex = requestedPage <= 1 ? 0 : Math.min(requestedPage - 1, lastPage);
        PageRequest page = PageRequest.of(pageIndex, PAGE_SIZE);
        if (total == 0) {
            return Page.empty(page);
        }

        String order = filter.sort() == Sort.COMPLETENESS ? " order by " + COMPLETENESS + " desc," : " order by";
        var resultQuery = entityManager.createQuery("""
                select new com.minhduc.careerconnect.dto.CandidateSearch$Result(
                    p.id, u.fullName, p.desiredPosition, p.desiredWorkLocation, %s, p.updatedAt)
                """.formatted(COMPLETENESS) + from + order + " p.updatedAt desc, p.id desc", Result.class);
        params.forEach(resultQuery::setParameter);
        return new PageImpl<>(resultQuery.setFirstResult((int) page.getOffset()).setMaxResults(PAGE_SIZE)
                .getResultList(), page, total);
    }

    private static String containsPattern(String value) {
        return "%" + value.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }
}
