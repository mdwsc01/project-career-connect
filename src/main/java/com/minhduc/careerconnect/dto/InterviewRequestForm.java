package com.minhduc.careerconnect.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;

public record InterviewRequestForm(
        @NotBlank(message = "Vui lòng nhập vị trí phỏng vấn.")
        @Size(max = 150, message = "Vị trí tối đa 150 ký tự.") String position,
        @NotNull(message = "Vui lòng chọn hình thức phỏng vấn.") Mode mode,
        @NotNull(message = "Vui lòng chọn thời gian đề xuất.")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime proposedTime,
        @Size(max = 2000, message = "Ghi chú tối đa 2.000 ký tự.") String note) {

    public enum Mode {
        ONLINE("Trực tuyến"), OFFLINE("Trực tiếp");

        private final String label;

        Mode(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }
}
