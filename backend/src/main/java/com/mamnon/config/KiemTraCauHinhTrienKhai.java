package com.mamnon.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * Chỉ chạy với profile {@code prod}: kiểm tra cấu hình lúc khởi động.
 * <ul>
 *   <li>LỖI (dừng khởi động): còn dùng khóa JWT dev, cookie refresh không Secure, CORS chưa có tên miền https.</li>
 *   <li>CẢNH BÁO (ghi log): chưa có Cloudinary (ảnh mất khi máy chủ khởi động lại), chưa có SMTP (OTP chỉ ghi ra file),
 *       VietQR còn tài khoản minh họa, tin mọi chứng chỉ CSDL.</li>
 * </ul>
 * Thà không chạy còn hơn chạy với khóa ký token mà ai đọc mã nguồn cũng biết.
 */
@Slf4j
@Component
@Profile("prod")
public class KiemTraCauHinhTrienKhai {

    /** Khóa JWT mặc định trong application.yml (chỉ dùng khi dev). Test kiểm tra 2 nơi khớp nhau. */
    static final String KHOA_JWT_DEV = "ZGV2LW9ubHktc2VjcmV0LW1hbW5vbi1ob2FuYW5nLWRvYW4yLTIwMjYtY2hhbmdlLW1l";
    static final String TAI_KHOAN_QR_MINH_HOA = "0000123456789";

    public record KetQua(List<String> loi, List<String> canhBao) {
    }

    public KiemTraCauHinhTrienKhai(Environment env) {
        KetQua kq = kiemTra(env::getProperty);
        kq.canhBao().forEach(c -> log.warn("Cấu hình triển khai: {}", c));
        if (!kq.loi().isEmpty()) {
            throw new IllegalStateException("Cấu hình triển khai chưa an toàn, dừng khởi động:\n - "
                    + String.join("\n - ", kq.loi()));
        }
        log.info("Cấu hình triển khai: đạt ({} cảnh báo)", kq.canhBao().size());
    }

    static KetQua kiemTra(Function<String, String> doc) {
        List<String> loi = new ArrayList<>();
        List<String> canhBao = new ArrayList<>();

        String khoa = trim(doc.apply("app.jwt.secret"));
        if (khoa.isEmpty() || KHOA_JWT_DEV.equals(khoa)) {
            loi.add("Chưa đặt JWT_SECRET (đang dùng khóa dev công khai trong mã nguồn)");
        }
        if (!"true".equalsIgnoreCase(trim(doc.apply("app.jwt.cookie-secure")))) {
            loi.add("COOKIE_SECURE phải là true khi chạy HTTPS (cookie refresh token)");
        }
        boolean coHttps = Arrays.stream(trim(doc.apply("app.cors.allowed-origins")).split(","))
                .map(KiemTraCauHinhTrienKhai::trim).anyMatch(o -> o.startsWith("https://"));
        if (!coHttps) {
            loi.add("CORS_ORIGINS chưa có tên miền frontend dạng https://... (VD https://mamnon.vercel.app)");
        }

        if (trim(doc.apply("app.upload.cloudinary.cloud-name")).isEmpty()
                || trim(doc.apply("app.upload.cloudinary.api-key")).isEmpty()
                || trim(doc.apply("app.upload.cloudinary.api-secret")).isEmpty()) {
            canhBao.add("Chưa cấu hình CLOUDINARY_*: ảnh lưu trên đĩa máy chủ, sẽ MẤT khi Render khởi động lại");
        }
        if (trim(doc.apply("spring.mail.host")).isEmpty()) {
            canhBao.add("Chưa đặt SPRING_MAIL_HOST: email mã OTP quên mật khẩu chỉ được ghi ra file, người dùng không nhận được");
        }
        if (TAI_KHOAN_QR_MINH_HOA.equals(trim(doc.apply("app.thanh-toan.so-tai-khoan")))) {
            canhBao.add("Mã VietQR đang trỏ tới tài khoản minh họa (đặt VIETQR_* nếu thu tiền thật)");
        }
        if (trim(doc.apply("spring.datasource.url")).contains("trustServerCertificate=true")) {
            canhBao.add("Kết nối CSDL tin mọi chứng chỉ: với Azure SQL nên đặt DB_TRUST_CERT=false");
        }
        return new KetQua(loi, canhBao);
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
