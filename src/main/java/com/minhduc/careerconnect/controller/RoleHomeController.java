package com.minhduc.careerconnect.controller;

import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.minhduc.careerconnect.repository.AdminDashboardRepository;

/**
 * Trang chủ riêng của từng vai trò, nơi chuyển tới sau khi đăng nhập.
 */
@Controller
public class RoleHomeController {

    private static final ZoneId DASHBOARD_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private final AdminDashboardRepository dashboard;

    public RoleHomeController(AdminDashboardRepository dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/me")
    public String studentHome() {
        return "me/home";
    }

    @GetMapping("/partner")
    public String partnerHome() {
        return "partner/home";
    }

    @GetMapping("/admin")
    public String adminHome(Model model) {
        model.addAttribute("dashboard", dashboard.load(LocalDate.now(DASHBOARD_ZONE)));
        return "admin/home";
    }
}
