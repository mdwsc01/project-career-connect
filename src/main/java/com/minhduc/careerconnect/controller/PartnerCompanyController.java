package com.minhduc.careerconnect.controller;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.validation.Valid;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.minhduc.careerconnect.dto.CompanyForm;
import com.minhduc.careerconnect.exception.InvalidFileException;
import com.minhduc.careerconnect.repository.CompanyRepository.PartnerCompany;
import com.minhduc.careerconnect.service.PartnerCompanyService;

@Controller
@RequestMapping("/partner/company")
public class PartnerCompanyController {

    private static final String VIEW = "partner/company";
    private static final String REDIRECT = "redirect:/partner/company";
    private static final Set<String> TOP_LEVEL_DOMAINS = loadTopLevelDomains();

    private final PartnerCompanyService companies;

    public PartnerCompanyController(PartnerCompanyService companies) {
        this.companies = companies;
    }

    @GetMapping
    public String view(Principal principal, Model model) {
        PartnerCompany company = companies.getCompany(principal.getName());
        model.addAttribute("company", company);
        model.addAttribute("form", company.details());
        return VIEW;
    }

    @PostMapping
    public String update(@Valid @ModelAttribute("form") CompanyForm form, BindingResult errors,
                         @RequestParam(required = false) MultipartFile logo, Principal principal,
                         Model model, RedirectAttributes redirect) {
        if (!errors.hasFieldErrors("website") && !validWebsite(form.website())) {
            errors.rejectValue("website", "invalidWebsite",
                    "Nhập website có tên miền hợp lệ, bắt đầu bằng http:// hoặc https://.");
        }
        if (!errors.hasErrors()) {
            try {
                companies.update(principal.getName(), form, logo);
                redirect.addFlashAttribute("successMessage", "Đã cập nhật thông tin công ty.");
                return REDIRECT;
            } catch (InvalidFileException exception) {
                model.addAttribute("logoError", exception.getMessage());
            }
        }
        model.addAttribute("company", companies.getCompany(principal.getName()));
        return VIEW;
    }

    @GetMapping("/logo")
    public ResponseEntity<Resource> logo(Principal principal) {
        Resource logo = companies.loadLogo(principal.getName());
        return ResponseEntity.ok()
                .contentType(MediaTypeFactory.getMediaType(logo).orElse(MediaType.APPLICATION_OCTET_STREAM))
                .cacheControl(CacheControl.noStore())
                .body(logo);
    }

    private static boolean validWebsite(String website) {
        if (website == null || website.isBlank()) {
            return true;
        }
        try {
            URI uri = URI.create(website.strip());
            if (uri.getHost() == null || uri.getUserInfo() != null || uri.getPort() > 65535
                    || !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
                return false;
            }
            String host = uri.getHost();
            if (host.endsWith(".")) {
                host = host.substring(0, host.length() - 1);
            }
            int lastDot = host.lastIndexOf('.');
            return lastDot > 0
                    && TOP_LEVEL_DOMAINS.contains(host.substring(lastDot + 1).toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static Set<String> loadTopLevelDomains() {
        // Snapshot: https://data.iana.org/TLD/tlds-alpha-by-domain.txt
        try {
            return new ClassPathResource("iana-tlds.txt").getContentAsString(StandardCharsets.UTF_8).lines()
                    .filter(line -> !line.isBlank() && !line.startsWith("#"))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException exception) {
            throw new UncheckedIOException("Không đọc được danh sách tên miền IANA.", exception);
        }
    }
}
