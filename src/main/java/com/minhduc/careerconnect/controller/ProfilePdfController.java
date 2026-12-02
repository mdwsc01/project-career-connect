package com.minhduc.careerconnect.controller;

import java.security.Principal;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.minhduc.careerconnect.service.ProfilePdfService;

@Controller
public class ProfilePdfController {

    private final ProfilePdfService pdfs;

    public ProfilePdfController(ProfilePdfService pdfs) {
        this.pdfs = pdfs;
    }

    @GetMapping("/me/profile/pdf")
    public ResponseEntity<byte[]> ownerPdf(Principal student) {
        return download(pdfs.forOwner(student.getName()));
    }

    @GetMapping("/partner/candidates/{id}/pdf")
    public ResponseEntity<byte[]> partnerPdf(@PathVariable long id) {
        return download(pdfs.forPartner(id));
    }

    private static ResponseEntity<byte[]> download(byte[] pdf) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("ho-so.pdf").build().toString())
                .body(pdf);
    }
}
