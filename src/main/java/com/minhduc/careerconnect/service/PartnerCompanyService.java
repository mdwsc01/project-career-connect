package com.minhduc.careerconnect.service;

import java.util.Set;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.minhduc.careerconnect.dto.CompanyForm;
import com.minhduc.careerconnect.exception.ResourceNotFoundException;
import com.minhduc.careerconnect.repository.CompanyRepository;
import com.minhduc.careerconnect.repository.CompanyRepository.PartnerCompany;

@Service
public class PartnerCompanyService {

    private static final String LOGO_DIR = "company-logos";
    private static final long MAX_LOGO_BYTES = 2L * 1024 * 1024;
    private static final Set<String> LOGO_EXTENSIONS = Set.of("jpg", "jpeg", "png");

    private final CompanyRepository companies;
    private final FileStorageService storage;

    public PartnerCompanyService(CompanyRepository companies, FileStorageService storage) {
        this.companies = companies;
        this.storage = storage;
    }

    public PartnerCompany getCompany(String email) {
        return companies.findForPartner(email).orElseThrow(PartnerCompanyService::companyNotFound);
    }

    public Resource loadLogo(String email) {
        PartnerCompany company = getCompany(email);
        if (!company.hasLogo()) {
            throw new ResourceNotFoundException("Công ty chưa có logo.");
        }
        return storage.load(LOGO_DIR, company.logoFile());
    }

    @Transactional
    public void update(String email, CompanyForm form, MultipartFile logo) {
        PartnerCompany company = companies.lockForPartner(email).orElseThrow(PartnerCompanyService::companyNotFound);
        String logoFile = company.logoFile();
        if (logo != null && (!logo.isEmpty() || (logo.getOriginalFilename() != null
                && !logo.getOriginalFilename().isBlank()))) {
            String replacement = storage.store(logo, LOGO_DIR, LOGO_EXTENSIONS, MAX_LOGO_BYTES,
                    "Logo chỉ nhận ảnh JPG hoặc PNG.").storedName();
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_COMMITTED) {
                        storage.delete(LOGO_DIR, company.logoFile());
                    } else if (status == STATUS_ROLLED_BACK) {
                        storage.delete(LOGO_DIR, replacement);
                    }
                }
            });
            logoFile = replacement;
        }
        companies.updateDetails(company.id(), form, logoFile);
    }

    private static ResourceNotFoundException companyNotFound() {
        return new ResourceNotFoundException("Tài khoản chưa được liên kết với công ty.");
    }
}
