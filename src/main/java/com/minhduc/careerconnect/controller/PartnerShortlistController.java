package com.minhduc.careerconnect.controller;

import java.net.URI;
import java.security.Principal;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.minhduc.careerconnect.repository.ShortlistRepository;

@Controller
@RequestMapping("/partner/shortlist")
public class PartnerShortlistController {

    private static final String LIST = "/partner/shortlist";
    private static final String SEARCH = "/partner/candidates";
    private static final int MAX_NOTE_LENGTH = 500;
    private final ShortlistRepository shortlist;

    public PartnerShortlistController(ShortlistRepository shortlist) {
        this.shortlist = shortlist;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "1") int page, Principal partner, Model model) {
        var entries = shortlist.findPage(partner.getName(), page);
        model.addAttribute("entries", entries);
        model.addAttribute("returnTo", LIST + "?page=" + (entries.getNumber() + 1));
        return "partner/shortlist";
    }

    @PostMapping("/{id}/add")
    public String add(@PathVariable long id, @RequestParam(defaultValue = "") String note,
                      @RequestParam(defaultValue = LIST) String returnTo, Principal partner, RedirectAttributes redirect) {
        if (validateNote(note, redirect)) {
            try {
                if (shortlist.add(partner.getName(), id, note.strip()) == 1) {
                    redirect.addFlashAttribute("successMessage", "Đã lưu ứng viên vào shortlist.");
                } else {
                    redirect.addFlashAttribute("errorMessage", "Không thể lưu ứng viên. Kiểm tra trạng thái hồ sơ và liên kết công ty.");
                }
            } catch (DuplicateKeyException exception) {
                redirect.addFlashAttribute("infoMessage", "Ứng viên đã có trong shortlist.");
            }
        }
        return redirectTo(returnTo, id);
    }

    @PostMapping("/{id}/note")
    public String note(@PathVariable long id, @RequestParam(defaultValue = "") String note,
                       @RequestParam(defaultValue = LIST) String returnTo, Principal partner, RedirectAttributes redirect) {
        if (validateNote(note, redirect)) {
            if (shortlist.updateNote(partner.getName(), id, note.strip()) == 1) {
                redirect.addFlashAttribute("successMessage", "Đã cập nhật ghi chú.");
            } else {
                redirect.addFlashAttribute("errorMessage", "Ứng viên không có trong shortlist của công ty.");
            }
        }
        return redirectTo(returnTo, id);
    }

    @PostMapping("/{id}/remove")
    public String remove(@PathVariable long id, @RequestParam(defaultValue = LIST) String returnTo,
                         Principal partner, RedirectAttributes redirect) {
        if (shortlist.remove(partner.getName(), id) == 1) {
            redirect.addFlashAttribute("successMessage", "Đã bỏ ứng viên khỏi shortlist.");
        } else {
            redirect.addFlashAttribute("infoMessage", "Ứng viên không có trong shortlist của công ty.");
        }
        return redirectTo(returnTo, id);
    }

    private static boolean validateNote(String note, RedirectAttributes redirect) {
        if (note.length() <= MAX_NOTE_LENGTH) {
            return true;
        }
        redirect.addFlashAttribute("errorMessage", "Ghi chú tối đa 500 ký tự.");
        return false;
    }

    private static String redirectTo(String target, long profileId) {
        try {
            URI uri = URI.create(target);
            String path = uri.getRawPath();
            if (uri.getScheme() == null && uri.getRawAuthority() == null && uri.getRawFragment() == null
                    && (LIST.equals(path) || SEARCH.equals(path) || (SEARCH + "/" + profileId).equals(path))) {
                return "redirect:" + uri.toASCIIString();
            }
        } catch (IllegalArgumentException exception) {
            // URL không hợp lệ thì quay về shortlist.
        }
        return "redirect:" + LIST;
    }
}
