package com.mamnon.email;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Gửi email văn bản thuần.
 * <ul>
 *   <li>Có SMTP (đặt SPRING_MAIL_HOST... => Spring Boot tạo JavaMailSender): gửi thật.</li>
 *   <li>Chưa có: ghi email ra file .txt trong thư mục app.email.hop-thu (dev / E2E đọc mã OTP từ đây).
 *       Thư mục này không được phục vụ qua HTTP.</li>
 * </ul>
 * Chạy bất đồng bộ: lỗi gửi chỉ ghi log, không làm hỏng (và không làm lộ thông tin qua) API gọi tới.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GuiEmail {

    private static final DateTimeFormatter TEN_FILE = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private final ObjectProvider<JavaMailSender> mailSender;
    private final EmailProperties properties;

    @Async
    public void gui(String den, String tieuDe, String noiDung) {
        JavaMailSender sender = mailSender.getIfAvailable();
        try {
            if (sender != null) {
                guiSmtp(sender, den, tieuDe, noiDung);
                log.info("Đã gửi email '{}' tới {}", tieuDe, anDiaChi(den));
            } else {
                Path file = ghiFile(den, tieuDe, noiDung);
                log.info("Chưa cấu hình SMTP: email '{}' được ghi vào {}", tieuDe, file.toAbsolutePath());
            }
        } catch (Exception e) {
            log.error("Gửi email '{}' tới {} thất bại: {}", tieuDe, anDiaChi(den), e.getMessage());
        }
    }

    private void guiSmtp(JavaMailSender sender, String den, String tieuDe, String noiDung) throws MessagingException {
        MimeMessage thu = sender.createMimeMessage();
        MimeMessageHelper h = new MimeMessageHelper(thu, false, StandardCharsets.UTF_8.name());
        h.setFrom(properties.tu());
        h.setTo(den);
        h.setSubject(tieuDe);
        h.setText(noiDung, false);
        sender.send(thu);
    }

    private Path ghiFile(String den, String tieuDe, String noiDung) throws IOException {
        Path thuMuc = Path.of(properties.hopThu());
        Files.createDirectories(thuMuc);
        String ten = LocalDateTime.now().format(TEN_FILE) + "-" + UUID.randomUUID().toString().substring(0, 8) + ".txt";
        String thu = "From: " + properties.tu() + "\nTo: " + den + "\nSubject: " + tieuDe + "\n\n" + noiDung + "\n";
        return Files.writeString(thuMuc.resolve(ten), thu, StandardCharsets.UTF_8);
    }

    /** "huy.nguyen@gmail.com" -> "h***@gmail.com" (log không chứa trọn địa chỉ email). */
    static String anDiaChi(String email) {
        int at = email == null ? -1 : email.indexOf('@');
        return at <= 0 ? "***" : email.charAt(0) + "***" + email.substring(at);
    }
}
