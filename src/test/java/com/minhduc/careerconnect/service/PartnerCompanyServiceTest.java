package com.minhduc.careerconnect.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.minhduc.careerconnect.dto.CompanyForm;
import com.minhduc.careerconnect.exception.InvalidFileException;
import com.minhduc.careerconnect.repository.CompanyRepository;
import com.minhduc.careerconnect.repository.CompanyRepository.PartnerCompany;

class PartnerCompanyServiceTest {

    private static final String EMAIL = "partner@example.com";
    private static final CompanyForm FORM = new CompanyForm("Công ty mẫu", null, null, null, null, null);
    private static final int TWO_MB = 2 * 1024 * 1024;

    @TempDir
    private Path uploads;

    private final CompanyRepository companies = mock(CompanyRepository.class);

    @Test
    void refusesLogoAboveTwoMbBeforeUpdatingCompany() throws IOException {
        PartnerCompanyService service = serviceWithExistingLogo();

        var failure = assertThrows(InvalidFileException.class,
                () -> service.update(EMAIL, FORM, png(TWO_MB + 1)));

        assertEquals("File vượt quá 2MB", failure.getMessage());
        verify(companies).lockForPartner(EMAIL);
        verifyNoMoreInteractions(companies);
        assertEquals(List.of("old.png"), savedLogos());
    }

    @Test
    void keepsOldLogoUntilCommitAndAcceptsExactlyTwoMb() throws IOException {
        PartnerCompanyService service = serviceWithExistingLogo();
        TransactionSynchronizationManager.initSynchronization();
        try {
            service.update(EMAIL, FORM, png(TWO_MB));
            assertEquals(2, savedLogos().size());
            complete(TransactionSynchronization.STATUS_COMMITTED);
            List<String> logos = savedLogos();
            assertEquals(1, logos.size());
            assertEquals(TWO_MB, Files.size(uploads.resolve("company-logos").resolve(logos.get(0))));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void removesNewLogoOnRollbackAndKeepsOldLogo() throws IOException {
        PartnerCompanyService service = serviceWithExistingLogo();
        doThrow(new IllegalStateException("Lỗi cập nhật")).when(companies)
                .updateDetails(eq(1L), eq(FORM), anyString());
        TransactionSynchronizationManager.initSynchronization();
        try {
            assertThrows(IllegalStateException.class, () -> service.update(EMAIL, FORM, png(8)));
            complete(TransactionSynchronization.STATUS_ROLLED_BACK);
            assertEquals(List.of("old.png"), savedLogos());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private PartnerCompanyService serviceWithExistingLogo() throws IOException {
        Path logos = Files.createDirectory(uploads.resolve("company-logos"));
        Files.createFile(logos.resolve("old.png"));
        when(companies.lockForPartner(EMAIL)).thenReturn(Optional.of(new PartnerCompany(1, FORM, "old.png")));
        return new PartnerCompanyService(companies, new FileStorageService(uploads.toString(), 5));
    }

    private List<String> savedLogos() throws IOException {
        try (var files = Files.list(uploads.resolve("company-logos"))) {
            return files.map(file -> file.getFileName().toString()).toList();
        }
    }

    private static MockMultipartFile png(int size) {
        byte[] bytes = new byte[size];
        byte[] signature = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10};
        System.arraycopy(signature, 0, bytes, 0, signature.length);
        return new MockMultipartFile("logo", "logo.png", "image/png", bytes);
    }

    private static void complete(int status) {
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(synchronization -> synchronization.afterCompletion(status));
    }
}
