package com.minhduc.careerconnect.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.springframework.util.MultiValueMap;

public record CandidateSearch(String keyword, String workLocation, List<SkillRequirement> skills, Sort sort) {

    public static final int MAX_SKILLS = 20;

    public enum Sort {UPDATED, COMPLETENESS}

    public record SkillRequirement(long skillId, int minimumLevel) {
    }

    public record Result(long id, String fullName, String desiredPosition, String workLocation,
                         int completeness, LocalDateTime updatedAt) {
    }

    public static boolean readSkills(MultiValueMap<String, String> params, Set<Long> availableSkills,
                                      List<SkillRequirement> requirements) {
        List<String> ids = params.getOrDefault("skill", List.of());
        List<String> levels = params.getOrDefault("level", List.of());
        if (ids.size() > CandidateSearch.MAX_SKILLS || (!levels.isEmpty() && levels.size() != ids.size())) {
            return false;
        }
        try {
            for (int i = 0; i < ids.size(); i++) {
                if (ids.get(i).isBlank()) {
                    continue;
                }
                long id = Long.parseLong(ids.get(i));
                int level = levels.isEmpty() ? 1 : Integer.parseInt(levels.get(i));
                SkillLevel.of(level);
                if (!availableSkills.contains(id)) {
                    return false;
                }
                requirements.add(new SkillRequirement(id, level));
            }
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
