package com.mamnon.service;

import com.mamnon.common.exception.AppException;
import com.mamnon.config.TruongProperties;
import com.mamnon.dto.auth.DatLaiMatKhauRequest;
import com.mamnon.email.GuiEmail;
import com.mamnon.entity.TaiKhoan;
import com.mamnon.repository.TaiKhoanRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quên mật khẩu bằng mã OTP 6 số gửi qua email.
 * <ul>
 *   <li>Bước 1 luôn trả lời giống nhau dù tài khoản có tồn tại / có email hay không (không dò được tài khoản).</li>
 *   <li>Mã hiệu lực 10 phút, sai 5 lần thì hủy, 60 giây mới gửi lại được (chống spam hộp thư).</li>
 *   <li>Chỉ lưu SHA-256(mã tài khoản + mã OTP) trong bộ nhớ, không lưu mã gốc, không thêm bảng
 *       (giữ 20 bảng). Giới hạn: khởi động lại máy chủ thì mã cũ mất (người dùng xin mã mới), chạy 1 máy chủ.</li>
 *   <li>Đặt lại thành công: xóa refresh token => mọi thiết bị đang đăng nhập phải đăng nhập lại.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuenMatKhauService {

    public static final Duration HIEU_LUC = Duration.ofMinutes(10);
    public static final Duration CHO_GUI_LAI = Duration.ofSeconds(60);
    public static final int SO_LAN_SAI_TOI_DA = 5;
    static final String MA_SAI = "Mã xác nhận không đúng hoặc đã hết hạn";

    private record MaOtp(String bam, Instant hetHan, Instant guiLuc, int soLanSai) {
    }

    private final Map<Integer, MaOtp> dsMa = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    private final TaiKhoanRepository taiKhoanRepository;
    private final PasswordEncoder passwordEncoder;
    private final GuiEmail guiEmail;
    private final TruongProperties truong;
    private final Clock clock;

    /** Bước 1: gửi mã nếu tài khoản tồn tại, đang hoạt động và có email. Không báo lại kết quả. */
    @Transactional(readOnly = true)
    public void guiMa(String dinhDanh) {
        TaiKhoan tk = timTaiKhoan(dinhDanh).orElse(null);
        if (tk == null || !Boolean.TRUE.equals(tk.getTrangThai()) || tk.getEmail() == null || tk.getEmail().isBlank()) {
            return;
        }
        Instant bayGio = clock.instant();
        MaOtp cu = dsMa.get(tk.getMaTaiKhoan());
        if (cu != null && cu.guiLuc().plus(CHO_GUI_LAI).isAfter(bayGio)) {
            return; // vừa gửi xong: không gửi thêm (người dùng đợi đếm ngược trên giao diện)
        }
        String ma = String.format("%06d", random.nextInt(1_000_000));
        dsMa.put(tk.getMaTaiKhoan(), new MaOtp(bam(tk.getMaTaiKhoan(), ma), bayGio.plus(HIEU_LUC), bayGio, 0));
        guiEmail.gui(tk.getEmail(), "Mã xác nhận đặt lại mật khẩu: " + ma, noiDungEmail(tk, ma));
        log.info("Đã tạo mã đặt lại mật khẩu cho tài khoản #{}", tk.getMaTaiKhoan());
    }

    /** Bước 2: kiểm tra mã rồi đặt mật khẩu mới. Mọi trường hợp sai đều cùng 1 thông báo. */
    @Transactional
    public void datLai(DatLaiMatKhauRequest req) {
        TaiKhoan tk = timTaiKhoan(req.dinhDanh()).orElseThrow(this::maSai);
        Instant bayGio = clock.instant();
        MaOtp otp = dsMa.get(tk.getMaTaiKhoan());
        if (otp == null || !otp.hetHan().isAfter(bayGio) || !Boolean.TRUE.equals(tk.getTrangThai())) {
            dsMa.remove(tk.getMaTaiKhoan());
            throw maSai();
        }
        boolean dung = MessageDigest.isEqual(otp.bam().getBytes(StandardCharsets.US_ASCII),
                bam(tk.getMaTaiKhoan(), req.maOtp()).getBytes(StandardCharsets.US_ASCII));
        if (!dung) {
            int soLanSai = otp.soLanSai() + 1;
            if (soLanSai >= SO_LAN_SAI_TOI_DA) {
                dsMa.remove(tk.getMaTaiKhoan());
                log.warn("Nhập sai mã đặt lại mật khẩu {} lần, hủy mã của tài khoản #{}", soLanSai, tk.getMaTaiKhoan());
            } else {
                dsMa.computeIfPresent(tk.getMaTaiKhoan(), (k, v) -> v == otp
                        ? new MaOtp(v.bam(), v.hetHan(), v.guiLuc(), soLanSai) : v);
            }
            throw maSai();
        }
        // Dùng 1 lần: xóa trước khi đổi mật khẩu (remove(key, value) => 2 yêu cầu song song chỉ 1 cái qua)
        if (!dsMa.remove(tk.getMaTaiKhoan(), otp)) {
            throw maSai();
        }
        tk.setMatKhauHash(passwordEncoder.encode(req.matKhauMoi()));
        tk.setRefreshToken(null);
        log.info("Tài khoản #{} đã đặt lại mật khẩu bằng mã email", tk.getMaTaiKhoan());
    }

    /** Hủy mã đang chờ (VD: đổi mật khẩu bằng cách khác, admin cấp lại mật khẩu). */
    public void huyMa(Integer maTaiKhoan) {
        dsMa.remove(maTaiKhoan);
    }

    private Optional<TaiKhoan> timTaiKhoan(String dinhDanh) {
        String d = dinhDanh == null ? "" : dinhDanh.trim();
        if (d.isEmpty()) {
            return Optional.empty();
        }
        return d.contains("@") ? taiKhoanRepository.findByEmail(d) : taiKhoanRepository.timTheoTenDangNhapHoacSdt(d);
    }

    private AppException maSai() {
        return new AppException(HttpStatus.BAD_REQUEST, MA_SAI, Map.of("maOtp", MA_SAI));
    }

    private String noiDungEmail(TaiKhoan tk, String ma) {
        return """
                Xin chào,

                Có yêu cầu đặt lại mật khẩu cho tài khoản "%s" tại %s.
                Mã xác nhận của bạn là: %s

                Mã có hiệu lực trong %d phút và chỉ dùng được 1 lần.
                Nếu bạn không yêu cầu, hãy bỏ qua email này: mật khẩu hiện tại vẫn giữ nguyên.

                %s
                %s - %s
                """.formatted(tk.getTenDangNhap(), truong.ten(), ma, HIEU_LUC.toMinutes(),
                truong.ten(), truong.diaChi(), truong.soDienThoai());
    }

    private static String bam(Integer maTaiKhoan, String ma) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest((maTaiKhoan + ":" + ma).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(h);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
