package com.minhduc.careerconnect.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.minhduc.careerconnect.dto.ProfileCompleteness;
import com.minhduc.careerconnect.dto.ProfileCompleteness.Item;
import com.minhduc.careerconnect.service.ProfileCompletenessCalculator.Input;

/** Unit test công thức mức hoàn thiện hồ sơ (task T4E7972). Ví dụ khớp với docs/profile-completeness.md. */
class ProfileCompletenessCalculatorTest {

    private final ProfileCompletenessCalculator calculator = new ProfileCompletenessCalculator();

    private static final String LONG_SUMMARY =
            "Sinh viên năm cuối ngành CNTT, yêu thích lập trình backend với Java và Spring Boot.";

    private Input empty() {
        return new Input(false, null, null, null, null, null, 0, 0, 0, 0);
    }

    private Input full() {
        return new Input(true, "Backend Developer", "Hà Nội", "0912345678", LocalDate.of(2004, 5, 1),
                LONG_SUMMARY, 1, 3, 1, 1);
    }

    @Test
    void tongTrongSo_bang100() {
        int total = calculator.calculate(empty()).items().stream().mapToInt(Item::weight).sum();
        assertThat(total).isEqualTo(100);
    }

    @Test
    void hoSoTrong_0PhanTram_thieuDu8Phan() {
        ProfileCompleteness result = calculator.calculate(empty());

        assertThat(result.percent()).isZero();
        assertThat(result.missingItems()).hasSize(8);
        assertThat(result.level()).isEqualTo("danger");
    }

    @Test
    void hoSoDayDu_100PhanTram_khongThieuGi() {
        ProfileCompleteness result = calculator.calculate(full());

        assertThat(result.percent()).isEqualTo(100);
        assertThat(result.isComplete()).isTrue();
        assertThat(result.missingItems()).isEmpty();
        assertThat(result.level()).isEqualTo("success");
    }

    @Test
    void anhHocVan3KyNang_45PhanTram() {
        ProfileCompleteness result = calculator.calculate(
                new Input(true, null, null, null, null, null, 1, 3, 0, 0));

        assertThat(result.percent()).isEqualTo(10 + 15 + 20);
        assertThat(result.level()).isEqualTo("danger");
    }

    @Test
    void chi2KyNang_khongDuocTinhPhanKyNang() {
        ProfileCompleteness result = calculator.calculate(
                new Input(true, null, null, null, null, null, 1, 2, 0, 0));

        assertThat(result.percent()).isEqualTo(25);
        assertThat(result.missingItems()).extracting(Item::key).contains("skills");
    }

    @Test
    void thieuChungChi_95PhanTram_mauXanh() {
        ProfileCompleteness result = calculator.calculate(new Input(true, "Backend", "Hà Nội", "0912345678",
                LocalDate.of(2004, 5, 1), LONG_SUMMARY, 2, 5, 3, 0));

        assertThat(result.percent()).isEqualTo(95);
        assertThat(result.missingItems()).extracting(Item::key).containsExactly("certificates");
        assertThat(result.level()).isEqualTo("success");
    }

    @Test
    void gioiThieuQuaNgan_khongDuocTinh() {
        ProfileCompleteness result = calculator.calculate(
                new Input(false, null, null, null, null, "   Tôi là An.   ", 0, 0, 0, 0));

        assertThat(result.percent()).isZero();
    }

    @Test
    void phanGhep_chiCoMotTruong_khongDuocTinh() {
        // có SĐT nhưng thiếu ngày sinh; có vị trí nhưng nơi làm việc chỉ toàn khoảng trắng
        ProfileCompleteness result = calculator.calculate(
                new Input(false, "Backend", "   ", "0912345678", null, null, 0, 0, 0, 0));

        assertThat(result.percent()).isZero();
        assertThat(result.missingItems()).extracting(Item::key).contains("careerGoal", "personal");
    }

    @Test
    void mucMau_theoNguong50Va80() {
        // 10+10+10+15+15 = 60% -> vàng
        ProfileCompleteness result = calculator.calculate(new Input(true, "Backend", "Hà Nội", "0912345678",
                LocalDate.of(2004, 5, 1), LONG_SUMMARY, 1, 0, 0, 0));

        assertThat(result.percent()).isEqualTo(60);
        assertThat(result.level()).isEqualTo("warning");
    }

    @Test
    void phanConThieu_coDuongDanDeBoSung() {
        ProfileCompleteness result = calculator.calculate(empty());

        assertThat(result.missingItems()).allSatisfy(item -> assertThat(item.link()).startsWith("/me/"));
    }
}
