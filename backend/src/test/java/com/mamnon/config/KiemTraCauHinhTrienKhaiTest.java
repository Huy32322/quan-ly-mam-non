package com.mamnon.config;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Ngày 15: kiểm tra cấu hình triển khai (unit test, không cần Spring context). */
class KiemTraCauHinhTrienKhaiTest {

    private static Map<String, String> cauHinhTot() {
        Map<String, String> m = new HashMap<>();
        m.put("app.jwt.secret", "a2hvYS1yaWVuZy1kYWktMzItYnl0ZS10cm8tbGVuLWNob2RlbW8tdGh1LW5naGllbQ==");
        m.put("app.jwt.cookie-secure", "true");
        m.put("app.cors.allowed-origins", "https://mamnon.vercel.app");
        m.put("app.upload.cloudinary.cloud-name", "demo");
        m.put("app.upload.cloudinary.api-key", "k");
        m.put("app.upload.cloudinary.api-secret", "s");
        m.put("spring.mail.host", "smtp.gmail.com");
        m.put("app.thanh-toan.so-tai-khoan", "1234567890");
        m.put("spring.datasource.url", "jdbc:sqlserver://x.database.windows.net:1433;encrypt=true;trustServerCertificate=false");
        return m;
    }

    @Test
    void cauHinhDayDu_KhongLoiKhongCanhBao() {
        KiemTraCauHinhTrienKhai.KetQua kq = KiemTraCauHinhTrienKhai.kiemTra(cauHinhTot()::get);
        assertThat(kq.loi()).isEmpty();
        assertThat(kq.canhBao()).isEmpty();
    }

    @Test
    void khoaJwtDev_CookieKhongSecure_CorsLocalhost_LaLoi() {
        Map<String, String> m = cauHinhTot();
        m.put("app.jwt.secret", KiemTraCauHinhTrienKhai.KHOA_JWT_DEV);
        m.put("app.jwt.cookie-secure", "false");
        m.put("app.cors.allowed-origins", "http://localhost:5173, http://mamnon.vercel.app");
        KiemTraCauHinhTrienKhai.KetQua kq = KiemTraCauHinhTrienKhai.kiemTra(m::get);
        assertThat(kq.loi()).hasSize(3)
                .anyMatch(l -> l.contains("JWT_SECRET"))
                .anyMatch(l -> l.contains("COOKIE_SECURE"))
                .anyMatch(l -> l.contains("CORS_ORIGINS"));

        m.remove("app.jwt.secret");
        assertThat(KiemTraCauHinhTrienKhai.kiemTra(m::get).loi()).anyMatch(l -> l.contains("JWT_SECRET"));
    }

    @Test
    void thieuDichVuPhu_ChiCanhBao() {
        Map<String, String> m = cauHinhTot();
        m.put("app.upload.cloudinary.api-secret", "");
        m.remove("spring.mail.host");
        m.put("app.thanh-toan.so-tai-khoan", KiemTraCauHinhTrienKhai.TAI_KHOAN_QR_MINH_HOA);
        m.put("spring.datasource.url", "jdbc:sqlserver://localhost:1433;encrypt=true;trustServerCertificate=true");
        KiemTraCauHinhTrienKhai.KetQua kq = KiemTraCauHinhTrienKhai.kiemTra(m::get);
        assertThat(kq.loi()).isEmpty();
        assertThat(kq.canhBao()).hasSize(4);
    }

    /** Hằng số trong code phải đúng là khóa dev trong application.yml, nếu không bản prod quên đặt khóa vẫn lọt. */
    @Test
    void khoaDev_KhopApplicationYml() throws Exception {
        String yml = Files.readString(Path.of("src/main/resources/application.yml"), StandardCharsets.UTF_8);
        assertThat(yml).contains("${JWT_SECRET:" + KiemTraCauHinhTrienKhai.KHOA_JWT_DEV + "}");
        assertThat(yml).contains("${VIETQR_ACCOUNT_NO:" + KiemTraCauHinhTrienKhai.TAI_KHOAN_QR_MINH_HOA + "}");
    }
}
