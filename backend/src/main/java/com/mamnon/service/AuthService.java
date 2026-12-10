package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import com.mamnon.dto.auth.DangNhapRequest;
import com.mamnon.dto.auth.DoiMatKhauRequest;
import com.mamnon.dto.auth.NguoiDungDto;
import com.mamnon.dto.auth.PhienDangNhapDto;
import com.mamnon.entity.GiaoVien;
import com.mamnon.entity.PhuHuynh;
import com.mamnon.entity.TaiKhoan;
import com.mamnon.repository.GiaoVienRepository;
import com.mamnon.repository.PhuHuynhRepository;
import com.mamnon.repository.TaiKhoanRepository;
import com.mamnon.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Đăng nhập / làm mới phiên / đăng xuất.
 * <p>Refresh token xoay vòng (rotation): mỗi lần làm mới cấp token mới và vô hiệu token cũ.
 * Nếu một token CŨ bị dùng lại (dấu hiệu bị đánh cắp) thì thu hồi luôn phiên hiện tại.
 * <p>Giới hạn đã biết: 01 cột RefreshToken/tài khoản => mỗi tài khoản 01 phiên; đăng nhập
 * trên thiết bị mới sẽ làm thiết bị cũ phải đăng nhập lại khi access token hết hạn.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    /** Kết quả nội bộ: phiên trả cho client + refresh token để controller đặt vào cookie. */
    public record KetQuaXacThuc(PhienDangNhapDto phien, String refreshToken) {
    }

    private static final String SAI_THONG_TIN = "Tên đăng nhập hoặc mật khẩu không đúng";
    private static final String PHIEN_HET_HAN = "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại";
    /** Hash giả để so khớp khi tài khoản không tồn tại: thời gian phản hồi như nhau, không dò được tài khoản. */
    private static final String HASH_GIA = "$2a$10$7EqJtq98hPqEX7fNZaFWoO5pB1K8l3D6Yl0vKXz8kM6r9mQh7bW3a";

    private final TaiKhoanRepository taiKhoanRepository;
    private final GiaoVienRepository giaoVienRepository;
    private final PhuHuynhRepository phuHuynhRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final QuenMatKhauService quenMatKhauService;

    @Transactional
    public KetQuaXacThuc dangNhap(DangNhapRequest req) {
        TaiKhoan tk = taiKhoanRepository.timTheoTenDangNhapHoacSdt(req.dinhDanh().trim()).orElse(null);
        if (tk == null) {
            passwordEncoder.matches(req.matKhau(), HASH_GIA);
            throw AppException.unauthorized(SAI_THONG_TIN);
        }
        if (!passwordEncoder.matches(req.matKhau(), tk.getMatKhauHash())) {
            log.info("Đăng nhập sai mật khẩu: {}", tk.getTenDangNhap());
            throw AppException.unauthorized(SAI_THONG_TIN);
        }
        // Kiểm tra khóa SAU mật khẩu: người không biết mật khẩu không dò được trạng thái tài khoản
        if (!Boolean.TRUE.equals(tk.getTrangThai())) {
            throw AppException.forbidden("Tài khoản đã bị khóa, vui lòng liên hệ nhà trường");
        }
        return capPhien(tk);
    }

    /**
     * noRollbackFor: khi phát hiện token cũ bị dùng lại hoặc tài khoản bị khóa, ta XÓA refresh token rồi mới
     * ném lỗi 401/403. Nếu để rollback như mặc định thì lệnh thu hồi phiên bị hủy theo => vô tác dụng.
     */
    @Transactional(noRollbackFor = AppException.class)
    public KetQuaXacThuc lamMoi(String refreshToken) {
        TaiKhoan tk = timTheoRefreshToken(refreshToken);
        if (!JwtService.bam(refreshToken).equals(tk.getRefreshToken())) {
            // Token hợp lệ về chữ ký nhưng không phải token mới nhất => đã bị dùng rồi => thu hồi phiên
            log.warn("Refresh token cũ bị dùng lại cho tài khoản #{} - thu hồi phiên", tk.getMaTaiKhoan());
            tk.setRefreshToken(null);
            throw AppException.unauthorized(PHIEN_HET_HAN);
        }
        if (!Boolean.TRUE.equals(tk.getTrangThai())) {
            tk.setRefreshToken(null);
            throw AppException.forbidden("Tài khoản đã bị khóa, vui lòng liên hệ nhà trường");
        }
        return capPhien(tk);
    }

    /** Đăng xuất: xóa refresh token trong CSDL (nếu token gửi lên đúng là token hiện hành). */
    @Transactional
    public void dangXuat(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        try {
            TaiKhoan tk = timTheoRefreshToken(refreshToken);
            if (JwtService.bam(refreshToken).equals(tk.getRefreshToken())) {
                tk.setRefreshToken(null);
            }
        } catch (AppException ignored) {
            // Token hết hạn / không hợp lệ: coi như đã đăng xuất
        }
    }

    /**
     * Đổi mật khẩu khi đang đăng nhập. Cấp phiên mới (refresh token mới thay token cũ) nên thiết bị
     * đang dùng vẫn đăng nhập, thiết bị khác (nếu có) phải đăng nhập lại. Mã OTP đang chờ (nếu có) bị hủy.
     */
    @Transactional
    public KetQuaXacThuc doiMatKhau(Integer maTaiKhoan, DoiMatKhauRequest req) {
        TaiKhoan tk = taiKhoanRepository.findById(maTaiKhoan)
                .orElseThrow(() -> AppException.unauthorized(PHIEN_HET_HAN));
        if (!passwordEncoder.matches(req.matKhauCu(), tk.getMatKhauHash())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Mật khẩu hiện tại không đúng",
                    Map.of("matKhauCu", "Mật khẩu hiện tại không đúng"));
        }
        if (req.matKhauMoi().equals(req.matKhauCu())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Mật khẩu mới phải khác mật khẩu hiện tại",
                    Map.of("matKhauMoi", "Mật khẩu mới phải khác mật khẩu hiện tại"));
        }
        tk.setMatKhauHash(passwordEncoder.encode(req.matKhauMoi()));
        quenMatKhauService.huyMa(maTaiKhoan);
        log.info("Tài khoản #{} đã đổi mật khẩu", maTaiKhoan);
        return capPhien(tk);
    }

    @Transactional(readOnly = true)
    public NguoiDungDto thongTin(Integer maTaiKhoan) {
        TaiKhoan tk = taiKhoanRepository.findById(maTaiKhoan)
                .orElseThrow(() -> AppException.unauthorized(PHIEN_HET_HAN));
        return taoNguoiDung(tk);
    }

    // ------------------------------------------------------------------

    private TaiKhoan timTheoRefreshToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw AppException.unauthorized(PHIEN_HET_HAN);
        }
        Jwt jwt;
        try {
            jwt = jwtService.giaiMaRefreshToken(refreshToken);
        } catch (JwtException e) {
            throw AppException.unauthorized(PHIEN_HET_HAN);
        }
        return taiKhoanRepository.findById(Integer.valueOf(jwt.getSubject()))
                .orElseThrow(() -> AppException.unauthorized(PHIEN_HET_HAN));
    }

    private KetQuaXacThuc capPhien(TaiKhoan tk) {
        NguoiDungDto nd = taoNguoiDung(tk);
        String accessToken = jwtService.taoAccessToken(tk.getMaTaiKhoan(), tk.getTenDangNhap(), nd.vaiTro(),
                nd.maGiaoVien(), nd.maPhuHuynh());
        String refreshToken = jwtService.taoRefreshToken(tk.getMaTaiKhoan());
        tk.setRefreshToken(JwtService.bam(refreshToken)); // entity managed => tự lưu khi commit
        return new KetQuaXacThuc(new PhienDangNhapDto(accessToken, jwtService.accessTokenTtlGiay(), nd), refreshToken);
    }

    private NguoiDungDto taoNguoiDung(TaiKhoan tk) {
        String vaiTro = tk.getVaiTro().getTenVaiTro();
        Integer maGiaoVien = null;
        Integer maPhuHuynh = null;
        String hoTen = "Quản trị viên";
        if (HangSo.TenVaiTro.GIAO_VIEN.equals(vaiTro)) {
            GiaoVien gv = giaoVienRepository.findByTaiKhoan_MaTaiKhoan(tk.getMaTaiKhoan())
                    .orElseThrow(() -> AppException.forbidden("Tài khoản giáo viên chưa có hồ sơ"));
            maGiaoVien = gv.getMaGiaoVien();
            hoTen = gv.getHoTen();
        } else if (HangSo.TenVaiTro.PHU_HUYNH.equals(vaiTro)) {
            PhuHuynh ph = phuHuynhRepository.findByTaiKhoan_MaTaiKhoan(tk.getMaTaiKhoan())
                    .orElseThrow(() -> AppException.forbidden("Tài khoản phụ huynh chưa có hồ sơ"));
            maPhuHuynh = ph.getMaPhuHuynh();
            hoTen = ph.getHoTen();
        }
        return new NguoiDungDto(tk.getMaTaiKhoan(), tk.getTenDangNhap(), vaiTro, hoTen, tk.getAnhDaiDien(),
                maGiaoVien, maPhuHuynh);
    }
}
