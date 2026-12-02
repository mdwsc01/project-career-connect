package com.minhduc.careerconnect.controller;

import java.util.List;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Cung cấp họ tên và số thông báo chưa đọc cho header chung.
 */
@ControllerAdvice
public class GlobalModelAdvice {

    private final JdbcTemplate jdbcTemplate;

    public GlobalModelAdvice(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @ModelAttribute("currentUserFullName")
    public String currentUserFullName() {
        String email = currentEmail();
        if (email == null) {
            return null;
        }
        try {
            List<String> names = jdbcTemplate.queryForList(
                    "SELECT full_name FROM users WHERE email = ?", String.class, email);
            return names.isEmpty() ? email : names.get(0);
        } catch (DataAccessException ex) {
            // Không để lỗi DB làm hỏng luôn trang lỗi; hiện email thay cho họ tên
            return email;
        }
    }

    @ModelAttribute("unreadNotificationCount")
    public Long unreadNotificationCount() {
        String email = currentEmail();
        if (email == null) {
            return null;
        }
        try {
            return jdbcTemplate.queryForObject("""
                    SELECT COUNT(*) FROM notifications n JOIN users u ON u.id = n.user_id
                    WHERE u.email = ? AND n.is_read = FALSE
                    """, Long.class, email);
        } catch (DataAccessException ex) {
            return null;
        }
    }

    private String currentEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken
                ? null : auth.getName();
    }
}
