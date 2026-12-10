package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import com.mamnon.dto.taikhoan.CapNhatHoSoRequest;
import com.mamnon.dto.taikhoan.HoSoCaNhanDto;
import com.mamnon.entity.PhuHuynh;
import com.mamnon.entity.TaiKhoan;
import com.mamnon.repository.GiaoVienRepository;
import com.mamnon.repository.PhuHuynhRepository;
import com.mamnon.repository.TaiKhoanRepository;
import com.mamnon.storage.AnhHopLe;
import com.mamnon.storage.LuuTruAnh;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;
import java.util.Map;

/** Hồ sơ cá nhân: mọi vai trò chỉ đọc / sửa tài khoản của chính mình (mã lấy từ token, không nhận từ URL). */
@Service
@RequiredArgsConstructor
public class HoSoService {

    private final TaiKhoanRepository taiKhoanRepository;
    private final GiaoVienRepository giaoVienRepository;
    private final PhuHuynhRepository phuHuynhRepository;
    private final LuuTruAnh luuTruAnh;

    @Transactional(readOnly = true)
    public HoSoCaNhanDto xem(Integer maTaiKhoan) {
        return taoDto(taiKhoan(maTaiKhoan));
    }

    @Transactional
    public HoSoCaNhanDto capNhat(Integer maTaiKhoan, CapNhatHoSoRequest req) {
        TaiKhoan tk = taiKhoan(maTaiKhoan);
        String email = req.email() == null || req.email().isBlank() ? null : req.email().trim().toLowerCase(Locale.ROOT);
        if (email != null && taiKhoanRepository.existsByEmailAndMaTaiKhoanNot(email, maTaiKhoan)) {
            throw new AppException(HttpStatus.CONFLICT, "Email này đã được dùng cho tài khoản khác",
                    Map.of("email", "Email này đã được dùng cho tài khoản khác"));
        }
        tk.setEmail(email);
        if (HangSo.TenVaiTro.PHU_HUYNH.equals(tk.getVaiTro().getTenVaiTro())) {
            PhuHuynh ph = phuHuynh(maTaiKhoan);
            if (req.diaChi() != null) {
                if (req.diaChi().isBlank()) {
                    throw new AppException(HttpStatus.BAD_REQUEST, "Vui lòng nhập địa chỉ",
                            Map.of("diaChi", "Vui lòng nhập địa chỉ"));
                }
                ph.setDiaChi(req.diaChi().trim());
            }
            if (req.ngheNghiep() != null) {
                ph.setNgheNghiep(req.ngheNghiep().isBlank() ? null : req.ngheNghiep().trim());
            }
        }
        return taoDto(tk);
    }

    @Transactional
    public HoSoCaNhanDto doiAnhDaiDien(Integer maTaiKhoan, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Vui lòng chọn ảnh", Map.of("anh", "Vui lòng chọn ảnh"));
        }
        TaiKhoan tk = taiKhoan(maTaiKhoan);
        tk.setAnhDaiDien(luuTruAnh.luu(AnhHopLe.kiemTra(file), "anh-dai-dien"));
        return taoDto(tk);
    }

    private TaiKhoan taiKhoan(Integer maTaiKhoan) {
        return taiKhoanRepository.findById(maTaiKhoan)
                .orElseThrow(() -> AppException.unauthorized("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại"));
    }

    private PhuHuynh phuHuynh(Integer maTaiKhoan) {
        return phuHuynhRepository.findByTaiKhoan_MaTaiKhoan(maTaiKhoan)
                .orElseThrow(() -> AppException.forbidden("Tài khoản phụ huynh chưa có hồ sơ"));
    }

    private HoSoCaNhanDto taoDto(TaiKhoan tk) {
        return switch (tk.getVaiTro().getTenVaiTro()) {
            case HangSo.TenVaiTro.GIAO_VIEN -> HoSoCaNhanDto.giaoVien(tk, giaoVienRepository
                    .findByTaiKhoan_MaTaiKhoan(tk.getMaTaiKhoan())
                    .orElseThrow(() -> AppException.forbidden("Tài khoản giáo viên chưa có hồ sơ")));
            case HangSo.TenVaiTro.PHU_HUYNH -> HoSoCaNhanDto.phuHuynh(tk, phuHuynh(tk.getMaTaiKhoan()));
            default -> HoSoCaNhanDto.admin(tk);
        };
    }
}
