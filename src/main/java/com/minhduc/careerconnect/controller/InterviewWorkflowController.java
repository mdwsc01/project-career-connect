package com.minhduc.careerconnect.controller;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.minhduc.careerconnect.repository.InterviewRequestRepository;
import com.minhduc.careerconnect.service.InterviewRequestService;

@Controller
public class InterviewWorkflowController {

    private static final String ADMIN = "/admin/interviews";
    private static final String STUDENT = "/me/interviews";
    private static final int MAX_REASON_LENGTH = 500;
    private final InterviewRequestRepository requests;
    private final InterviewRequestService service;

    public InterviewWorkflowController(InterviewRequestRepository requests, InterviewRequestService service) {
        this.requests = requests;
        this.service = service;
    }

    @GetMapping(ADMIN)
    public String admin(Model model) {
        model.addAttribute("requests", requests.forAdmin());
        return "interviews/workflow";
    }

    @GetMapping(STUDENT)
    public String student(Principal principal, Model model) {
        model.addAttribute("requests", requests.forStudent(principal.getName()));
        model.addAttribute("maxReasonLength", MAX_REASON_LENGTH);
        return "interviews/workflow";
    }

    @PostMapping(ADMIN + "/{id}/forward")
    public String forward(@PathVariable long id, RedirectAttributes redirect) {
        feedback(redirect, service.forward(id), "Đã chuyển yêu cầu cho sinh viên.");
        return "redirect:" + ADMIN;
    }

    @PostMapping(ADMIN + "/{id}/cancel")
    public String cancel(@PathVariable long id, RedirectAttributes redirect) {
        feedback(redirect, requests.cancel(id), "Đã hủy yêu cầu phỏng vấn.");
        return "redirect:" + ADMIN;
    }

    @PostMapping(STUDENT + "/{id}/accept")
    public String accept(@PathVariable long id, Principal principal, RedirectAttributes redirect) {
        feedback(redirect, service.respond(id, principal.getName(), null), "Đã chấp nhận và chốt lịch phỏng vấn.");
        return "redirect:" + STUDENT;
    }

    @PostMapping(STUDENT + "/{id}/decline")
    public String decline(@PathVariable long id, @RequestParam(defaultValue = "") String reason,
                          Principal principal, RedirectAttributes redirect) {
        String message = reason.strip();
        if (message.isEmpty() || message.length() > MAX_REASON_LENGTH) {
            redirect.addFlashAttribute("errorMessage", "Nhập lý do từ chối từ 1 đến 500 ký tự.");
        } else {
            feedback(redirect, service.respond(id, principal.getName(), message), "Đã từ chối lời mời phỏng vấn.");
        }
        return "redirect:" + STUDENT;
    }

    private static void feedback(RedirectAttributes redirect, boolean changed, String success) {
        if (changed) {
            redirect.addFlashAttribute("successMessage", success);
        } else {
            redirect.addFlashAttribute("errorMessage", "Không thể thực hiện thao tác với yêu cầu này.");
        }
    }
}
