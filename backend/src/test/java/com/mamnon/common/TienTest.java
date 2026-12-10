package com.mamnon.common;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/** Đọc số tiền bằng chữ trên biên lai. */
class TienTest {

    private static String chu(long n) {
        return Tien.bangChu(BigDecimal.valueOf(n));
    }

    @Test
    void docSoTienBangChu() {
        assertThat(chu(0)).isEqualTo("Không đồng");
        assertThat(chu(5)).isEqualTo("Năm đồng");
        assertThat(chu(11)).isEqualTo("Mười một đồng");
        assertThat(chu(15)).isEqualTo("Mười lăm đồng");
        assertThat(chu(21)).isEqualTo("Hai mươi mốt đồng");
        assertThat(chu(24)).isEqualTo("Hai mươi tư đồng");
        assertThat(chu(105)).isEqualTo("Một trăm lẻ năm đồng");
        assertThat(chu(110)).isEqualTo("Một trăm mười đồng");
        assertThat(chu(45_000)).isEqualTo("Bốn mươi lăm nghìn đồng");
        assertThat(chu(1_835_000)).isEqualTo("Một triệu tám trăm ba mươi lăm nghìn đồng");
        assertThat(chu(1_050_000)).isEqualTo("Một triệu không trăm năm mươi nghìn đồng");
        assertThat(chu(1_000_005)).isEqualTo("Một triệu không trăm lẻ năm đồng");
        assertThat(chu(2_000_000_000L)).isEqualTo("Hai tỷ đồng");
        assertThat(chu(1_001_000_000L)).isEqualTo("Một tỷ không trăm lẻ một triệu đồng");
    }

    @Test
    void dinhDangTien() {
        assertThat(Tien.vn(new BigDecimal("1835000.00"))).isEqualTo("1.835.000 đ");
        assertThat(Tien.vn(BigDecimal.ZERO)).isEqualTo("0 đ");
    }
}
