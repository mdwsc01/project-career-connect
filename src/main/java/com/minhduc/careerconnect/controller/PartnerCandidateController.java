package com.minhduc.careerconnect.controller;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.minhduc.careerconnect.dto.CandidateSearch;
import com.minhduc.careerconnect.dto.CandidateSearch.Result;
import com.minhduc.careerconnect.dto.CandidateSearch.SkillRequirement;
import com.minhduc.careerconnect.dto.CandidateSearch.Sort;
import com.minhduc.careerconnect.dto.SkillLevel;
import com.minhduc.careerconnect.repository.CandidateSearchRepository;
import com.minhduc.careerconnect.repository.ShortlistRepository;
import com.minhduc.careerconnect.repository.SkillRepository;
import com.minhduc.careerconnect.repository.SkillRepository.Skill;

@Controller
public class PartnerCandidateController {

    private final CandidateSearchRepository candidates;
    private final SkillRepository skills;
    private final ShortlistRepository shortlist;

    public PartnerCandidateController(CandidateSearchRepository candidates, SkillRepository skills,
                                      ShortlistRepository shortlist) {
        this.candidates = candidates;
        this.skills = skills;
        this.shortlist = shortlist;
    }

    @GetMapping("/partner/search")
    public String legacySearch() {
        return "redirect:/partner/candidates";
    }

    @GetMapping("/partner/candidates")
    public String search(@RequestParam(defaultValue = "") String q,
                         @RequestParam(defaultValue = "") String location,
                         @RequestParam(defaultValue = "UPDATED") String sort,
                         @RequestParam(defaultValue = "1") int page,
                         @RequestParam MultiValueMap<String, String> params, Principal partner,
                         HttpServletRequest request, Model model) {
        List<Skill> options = skills.search(null, null, "SHOWN");
        var availableSkills = options.stream().map(Skill::id).collect(Collectors.toSet());
        List<SkillRequirement> requirements = new ArrayList<>();
        boolean valid = CandidateSearch.readSkills(params, availableSkills, requirements);
        Sort order = "COMPLETENESS".equals(sort) ? Sort.COMPLETENESS : Sort.UPDATED;
        CandidateSearch filter = new CandidateSearch(q.strip(), location.strip(), List.copyOf(requirements), order);

        model.addAttribute("filter", filter);
        model.addAttribute("skillOptions", options);
        model.addAttribute("levels", SkillLevel.values());
        model.addAttribute("maxSkills", CandidateSearch.MAX_SKILLS);
        model.addAttribute("skillRows", requirements.isEmpty()
                ? List.of(new SkillRequirement(0, 1)) : requirements);
        model.addAttribute("skillIds", requirements.stream().map(SkillRequirement::skillId).toList());
        model.addAttribute("minimumLevels", requirements.stream().map(SkillRequirement::minimumLevel).toList());
        if (valid) {
            Page<Result> result = candidates.search(filter, page);
            model.addAttribute("result", result);
            model.addAttribute("shortlistedIds", shortlist.savedIds(partner.getName(),
                    result.stream().map(Result::id).toList()));
            String query = request.getQueryString();
            model.addAttribute("returnTo", "/partner/candidates" + (query == null ? "" : "?" + query));
        } else {
            model.addAttribute("result", Page.empty());
            model.addAttribute("filterError", "Kiểm tra kỹ năng và mức tối thiểu (từ 1 đến 5), rồi tìm lại.");
        }
        return "partner/candidates";
    }
}
