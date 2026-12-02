package com.minhduc.careerconnect.controller;

import java.security.Principal;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.minhduc.careerconnect.dto.InterviewRequestForm;
import com.minhduc.careerconnect.dto.InterviewRequestForm.Mode;
import com.minhduc.careerconnect.exception.BusinessException;
import com.minhduc.careerconnect.exception.ResourceNotFoundException;
import com.minhduc.careerconnect.repository.InterviewRequestRepository;
import com.minhduc.careerconnect.service.InterviewRequestService;

@Controller
@RequestMapping("/partner/interviews")
public class PartnerInterviewController {

    private final InterviewRequestRepository requests;
    private final InterviewRequestService service;

    public PartnerInterviewController(InterviewRequestRepository requests, InterviewRequestService service) {
        this.requests = requests;
        this.service = service;
    }

    @GetMapping
    public String list(Principal partner, Model model) {
        model.addAttribute("requests", requests.sentBy(partner.getName()));
        return "partner/interviews/list";
    }

    @GetMapping("/new/{id}")
    public String form(@PathVariable long id, Model model) {
        model.addAttribute("form", new InterviewRequestForm(null, null, null, null));
        return renderForm(id, model);
    }

    @PostMapping("/new/{id}")
    public String send(@PathVariable long id, @Valid @ModelAttribute("form") InterviewRequestForm form,
                       BindingResult errors, Principal partner, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                service.send(partner.getName(), id, form);
                redirect.addFlashAttribute("successMessage", "Đã gửi yêu cầu phỏng vấn.");
                return "redirect:/partner/interviews";
            } catch (BusinessException exception) {
                model.addAttribute("errorMessage", exception.getMessage());
            }
        }
        return renderForm(id, model);
    }

    private String renderForm(long id, Model model) {
        model.addAttribute("recipient", requests.recipient(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hồ sơ", id)));
        model.addAttribute("modes", Mode.values());
        return "partner/interviews/form";
    }
}
