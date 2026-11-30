package com.minhduc.careerconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CompanyForm(
        @NotBlank(message = "Vui lòng nhập tên công ty.")
        @Size(max = 200, message = "Tên công ty tối đa 200 ký tự.") String name,
        @Size(max = 100, message = "Lĩnh vực tối đa 100 ký tự.") String industry,
        @Size(max = 50, message = "Quy mô tối đa 50 ký tự.") String sizeRange,
        @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự.") String address,
        @Size(max = 255, message = "Website tối đa 255 ký tự.") String website,
        @Size(max = 10000, message = "Giới thiệu tối đa 10.000 ký tự.") String description) {
}
