package com.mamnon.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * BMI và đánh giá thể chất THAM KHẢO cho trẻ 2 - 6 tuổi.
 * Ngưỡng làm tròn gần đúng theo bảng BMI theo tuổi của WHO (khoảng -2SD, +2SD, +3SD gần như không đổi
 * trong giai đoạn 2 - 6 tuổi): dưới 13 gầy, 13 - dưới 17,5 bình thường, 17,5 - dưới 19 thừa cân, từ 19 béo phì.
 * Trẻ dưới 24 tháng không tự đánh giá (ngưỡng khác nhiều theo tháng tuổi), giáo viên tự ghi nếu cần.
 * Frontend dùng cùng ngưỡng: frontend/src/utils/bmi.js.
 */
public final class DanhGiaBmi {

    public static final String GAY = "Gầy (BMI thấp)";
    public static final String BINH_THUONG = "Bình thường";
    public static final String THUA_CAN = "Thừa cân";
    public static final String BEO_PHI = "Béo phì";
    public static final int TU_THANG = 24;

    private static final BigDecimal NGUONG_GAY = new BigDecimal("13.0");
    private static final BigDecimal NGUONG_THUA_CAN = new BigDecimal("17.5");
    private static final BigDecimal NGUONG_BEO_PHI = new BigDecimal("19.0");

    private DanhGiaBmi() {
    }

    /** BMI = cân nặng (kg) / chiều cao (m)^2, làm tròn 2 chữ số. */
    public static BigDecimal bmi(BigDecimal chieuCaoCm, BigDecimal canNangKg) {
        BigDecimal m = chieuCaoCm.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);
        return canNangKg.divide(m.multiply(m), 2, RoundingMode.HALF_UP);
    }

    /** null nếu trẻ dưới 24 tháng. */
    public static String danhGia(BigDecimal bmi, int tuoiThang) {
        if (tuoiThang < TU_THANG) {
            return null;
        }
        if (bmi.compareTo(NGUONG_GAY) < 0) {
            return GAY;
        }
        if (bmi.compareTo(NGUONG_THUA_CAN) < 0) {
            return BINH_THUONG;
        }
        return bmi.compareTo(NGUONG_BEO_PHI) < 0 ? THUA_CAN : BEO_PHI;
    }
}
