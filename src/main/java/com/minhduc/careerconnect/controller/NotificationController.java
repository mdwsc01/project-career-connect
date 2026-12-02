package com.minhduc.careerconnect.controller;

import java.security.Principal;
import java.util.regex.Pattern;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.minhduc.careerconnect.exception.ResourceNotFoundException;
import com.minhduc.careerconnect.repository.NotificationRepository;

@Controller
@RequestMapping("/notifications")
public class NotificationController {

    private static final Pattern DESTINATION = Pattern.compile(
            "/me/profile|/(?:admin|me|partner)/interviews(?:#interview-[0-9]+)?");
    private final NotificationRepository notifications;

    public NotificationController(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    public String list(Principal principal, @RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("notices", notifications.findPage(principal.getName(), page));
        return "notifications/list";
    }

    @PostMapping("/{id}/read")
    public String open(@PathVariable long id, Principal principal) {
        String link = notifications.read(principal.getName(), id)
                .orElseThrow(() -> new ResourceNotFoundException("Thông báo", id));
        return "redirect:" + (DESTINATION.matcher(link).matches() ? link : "/notifications");
    }

    @PostMapping("/read-all")
    public String readAll(Principal principal) {
        notifications.readAll(principal.getName());
        return "redirect:/notifications";
    }
}
