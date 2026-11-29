package com.minhduc.careerconnect.dto;

import java.util.List;

/**
 * Kết quả tính mức hoàn thiện hồ sơ (task T4E7972).
 *
 * @param percent tổng trọng số các phần đã hoàn thành (0–100)
 * @param items   từng phần, theo thứ tự hiển thị
 */
public record ProfileCompleteness(int percent, List<Item> items) {

    /** Một phần của hồ sơ. */
    public record Item(String key, String label, int weight, boolean done, String hint, String link) {
    }

    public List<Item> missingItems() {
        return items.stream().filter(i -> !i.done()).toList();
    }

    public boolean isComplete() {
        return percent >= 100;
    }

    /** Màu thanh tiến độ: dưới 50% đỏ, dưới 80% vàng, còn lại xanh. */
    public String level() {
        if (percent < 50) {
            return "danger";
        }
        return percent < 80 ? "warning" : "success";
    }
}
