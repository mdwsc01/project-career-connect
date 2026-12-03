package com.minhduc.careerconnect.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.minhduc.careerconnect.dto.CandidateSearch;
import com.minhduc.careerconnect.dto.CandidateSearch.Result;
import com.minhduc.careerconnect.dto.CandidateSearch.SkillRequirement;
import com.minhduc.careerconnect.dto.CandidateSearch.Sort;
import com.minhduc.careerconnect.repository.CandidateSearchRepository;
import com.minhduc.careerconnect.repository.SkillRepository;
import com.minhduc.careerconnect.repository.SkillRepository.Skill;

@RestController
public class CandidateApiController {

    public record Results(List<Result> items, int page, int pageSize, long totalItems, int totalPages) {}

    private final CandidateSearchRepository candidates;
    private final SkillRepository skills;
    private final JdbcTemplate jdbc;
    private final String partnerEmail;
    private final byte[] keyDigest;

    public CandidateApiController(CandidateSearchRepository candidates, SkillRepository skills, JdbcTemplate jdbc,
                                  @Value("${CANDIDATE_API_PARTNER_EMAIL:}") String partnerEmail,
                                  @Value("${CANDIDATE_API_KEY_SHA256:}") String digest) {
        this.candidates = candidates;
        this.skills = skills;
        this.jdbc = jdbc;
        this.partnerEmail = partnerEmail.strip();
        this.keyDigest = digest.isBlank() ? new byte[0] : HexFormat.of().parseHex(digest.strip());
        if (keyDigest.length != 0 && keyDigest.length != 32) {
            throw new IllegalArgumentException("CANDIDATE_API_KEY_SHA256 phải có đúng 64 ký tự hex.");
        }
    }

    @GetMapping("/api/candidates")
    public ResponseEntity<?> search(@RequestHeader(name = "X-API-Key", required = false) String key,
                                    @RequestParam MultiValueMap<String, String> params) {
        if (!authorized(key)) {
            return ResponseEntity.status(401).cacheControl(CacheControl.noStore())
                    .body(Map.of("error", "API key không hợp lệ."));
        }
        int page;
        try {
            String value = params.getFirst("page");
            page = value == null || value.isBlank() ? 1 : Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return invalid("Trang phải là số nguyên.");
        }
        var options = skills.search(null, null, "SHOWN").stream().map(Skill::id).collect(Collectors.toSet());
        List<SkillRequirement> requirements = new ArrayList<>();
        if (!CandidateSearch.readSkills(params, options, requirements)) {
            return invalid("Kiểm tra kỹ năng và mức tối thiểu (từ 1 đến 5).");
        }
        var order = "COMPLETENESS".equals(params.getFirst("sort")) ? Sort.COMPLETENESS : Sort.UPDATED;
        var result = candidates.search(new CandidateSearch(text(params, "q"), text(params, "location"),
                List.copyOf(requirements), order), page);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Results(
                result.getContent(), result.getNumber() + 1, result.getSize(), result.getTotalElements(), result.getTotalPages()));
    }

    private boolean authorized(String key) {
        if (key == null || key.isBlank() || key.length() > 256 || keyDigest.length == 0 || partnerEmail.isEmpty()
                || !MessageDigest.isEqual(keyDigest, sha256(key))) {
            return false;
        }
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM users WHERE email = ? AND role = 'PARTNER' AND is_locked = FALSE)
                """, Boolean.class, partnerEmail));
    }

    private static byte[] sha256(String key) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 không khả dụng.", exception);
        }
    }

    private static String text(MultiValueMap<String, String> params, String name) {
        String value = params.getFirst(name);
        return value == null ? "" : value.strip();
    }

    private static ResponseEntity<Map<String, String>> invalid(String message) {
        return ResponseEntity.badRequest().cacheControl(CacheControl.noStore()).body(Map.of("error", message));
    }
}
