package com.minhduc.careerconnect.dto;

import java.time.LocalDateTime;
import java.util.List;

public record CandidateSearch(String keyword, String workLocation, List<SkillRequirement> skills, Sort sort) {

    public static final int MAX_SKILLS = 20;

    public enum Sort {UPDATED, COMPLETENESS}

    public record SkillRequirement(long skillId, int minimumLevel) {
    }

    public record Result(long id, String fullName, String desiredPosition, String workLocation,
                         int completeness, LocalDateTime updatedAt) {
    }
}
