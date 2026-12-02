package com.minhduc.careerconnect.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import com.minhduc.careerconnect.dto.ProfilePreview;
import com.minhduc.careerconnect.repository.ProfileRepository.MyProfile;
import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder.FontStyle;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

@Service
public class ProfilePdfService {

    private static final String FONT = "Noto Sans";
    private static final Pattern INVALID_XML = Pattern.compile("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\uFFFE\\uFFFF]");
    private static final Pattern EMAIL = Pattern.compile("[\\p{L}\\p{N}._%+\\-]+@[\\p{L}\\p{N}.\\-]+\\.[\\p{L}]{2,}");
    private static final Pattern PHONE = Pattern.compile("(?<![\\p{L}\\p{N}])\\+?\\d(?:[ .()\\-]*\\d){8,14}(?!\\d)");

    private final MyProfileService profiles;
    private final ProfilePreviewService previews;
    private final TemplateEngine templateEngine = createTemplateEngine();

    public ProfilePdfService(MyProfileService profiles, ProfilePreviewService previews) {
        this.profiles = profiles;
        this.previews = previews;
    }

    public byte[] forOwner(String email) {
        MyProfile owner = profiles.getMyProfile(email);
        return render(previews.getPreview(owner.profileId()), owner.email(), owner.phone(), false);
    }

    public byte[] forPartner(long id) {
        return render(previews.getPublicPreview(id), null, null, true);
    }

    private byte[] render(ProfilePreview preview, String email, String phone, boolean redactContact) {
        Context context = new Context(Locale.forLanguageTag("vi-VN"));
        context.setVariable("profile", preview);
        context.setVariable("email", email);
        context.setVariable("phone", phone);
        context.setVariable("text", new PdfText(redactContact));

        String html = templateEngine.process("profiles/pdf", context);
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        PdfRendererBuilder builder = new PdfRendererBuilder();
        builder.withHtmlContent(html, null);
        builder.useUriResolver((base, uri) -> null);
        builder.useFont(() -> openFont("NotoSans-Regular.ttf"), FONT, 400, FontStyle.NORMAL, true);
        builder.useFont(() -> openFont("NotoSans-Bold.ttf"), FONT, 700, FontStyle.NORMAL, true);
        builder.toStream(pdf);
        try {
            builder.run();
        } catch (IOException exception) {
            throw new UncheckedIOException("Không tạo được hồ sơ PDF.", exception);
        }
        return pdf.toByteArray();
    }

    private static SpringTemplateEngine createTemplateEngine() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setCharacterEncoding(StandardCharsets.UTF_8.name());
        resolver.setTemplateMode(TemplateMode.XML);
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        return engine;
    }

    private static InputStream openFont(String file) {
        try {
            return new ClassPathResource("fonts/" + file).getInputStream();
        } catch (IOException exception) {
            throw new UncheckedIOException("Không đọc được phông chữ PDF.", exception);
        }
    }

    public record PdfText(boolean redactContact) {
        public String format(String value) {
            if (value == null) {
                return "";
            }
            String normalized = INVALID_XML.matcher(Normalizer.normalize(value, Normalizer.Form.NFC)).replaceAll("");
            return redactContact ? PHONE.matcher(EMAIL.matcher(normalized).replaceAll("[đã ẩn]")).replaceAll("[đã ẩn]")
                    : normalized;
        }
    }
}
