package com.mamnon.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Tách từ khóa dị ứng, dò trong món ăn; BMI và ngưỡng đánh giá tham khảo. */
class DiUngVaBmiTest {

    @Test
    void tachTuKhoaDiUng() {
        assertThat(DiUng.tuKhoa("Dị ứng tôm, cua")).containsExactly("tôm", "cua");
        assertThat(DiUng.tuKhoa("Dị ứng sữa bò (dùng sữa đậu nành thay thế)")).containsExactly("sữa bò");
        assertThat(DiUng.tuKhoa("dị ứng với đậu phộng và trứng")).containsExactly("đậu phộng", "trứng");
        assertThat(DiUng.tuKhoa("Hải sản; mè")).containsExactly("hải sản", "mè");
        assertThat(DiUng.tuKhoa(null)).isEmpty();
        assertThat(DiUng.tuKhoa("   ")).isEmpty();
    }

    @Test
    void doTimNguyenTuTrongMonAn() {
        List<String> k = DiUng.tuKhoa("Dị ứng tôm, cua");
        assertThat(DiUng.timTrong(k, "Mì nui bò", "Cơm, Tôm rim, canh mồng tơi", "Bánh quy")).containsExactly("tôm");
        assertThat(DiUng.timTrong(k, "Bún riêu cua", null)).containsExactly("cua");
        // "cua" không khớp nhầm trong "của", "chua"; "tôm" không khớp trong từ dài hơn
        assertThat(DiUng.timTrong(k, "Canh chua cá của bé", "Tômmy")).isEmpty();
        assertThat(DiUng.timTrong(DiUng.tuKhoa("Dị ứng trứng"), "Thịt kho trứng cút")).containsExactly("trứng");
        assertThat(DiUng.timTrong(List.of(), "tôm")).isEmpty();
    }

    @Test
    void bmiVaDanhGia() {
        assertThat(DanhGiaBmi.bmi(new BigDecimal("114.2"), new BigDecimal("19.5"))).isEqualByComparingTo("14.95");
        assertThat(DanhGiaBmi.danhGia(new BigDecimal("15.00"), 23)).isNull();
        assertThat(DanhGiaBmi.danhGia(new BigDecimal("12.99"), 30)).isEqualTo(DanhGiaBmi.GAY);
        assertThat(DanhGiaBmi.danhGia(new BigDecimal("13.00"), 30)).isEqualTo(DanhGiaBmi.BINH_THUONG);
        assertThat(DanhGiaBmi.danhGia(new BigDecimal("17.50"), 60)).isEqualTo(DanhGiaBmi.THUA_CAN);
        assertThat(DanhGiaBmi.danhGia(new BigDecimal("19.00"), 60)).isEqualTo(DanhGiaBmi.BEO_PHI);
    }
}
