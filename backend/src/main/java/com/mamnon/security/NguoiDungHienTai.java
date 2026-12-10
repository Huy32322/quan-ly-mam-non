package com.mamnon.security;

import com.mamnon.common.HangSo;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Người dùng đang gọi API, đọc từ access token.
 * Dùng trong controller: {@code @AuthenticationPrincipal Jwt jwt} rồi {@code NguoiDungHienTai.tu(jwt)}.
 */
public record NguoiDungHienTai(Integer maTaiKhoan, String tenDangNhap, String vaiTro,
                               Integer maGiaoVien, Integer maPhuHuynh) {

    public static NguoiDungHienTai tu(Jwt jwt) {
        return new NguoiDungHienTai(
                Integer.valueOf(jwt.getSubject()),
                jwt.getClaimAsString(JwtService.CLAIM_TEN_DANG_NHAP),
                jwt.getClaimAsString(JwtService.CLAIM_VAI_TRO),
                laySo(jwt, JwtService.CLAIM_MA_GIAO_VIEN),
                laySo(jwt, JwtService.CLAIM_MA_PHU_HUYNH));
    }

    private static Integer laySo(Jwt jwt, String claim) {
        Object v = jwt.getClaim(claim);
        return v instanceof Number n ? n.intValue() : null;
    }

    public boolean laAdmin() {
        return HangSo.TenVaiTro.ADMIN.equals(vaiTro);
    }

    public boolean laGiaoVien() {
        return HangSo.TenVaiTro.GIAO_VIEN.equals(vaiTro);
    }

    public boolean laPhuHuynh() {
        return HangSo.TenVaiTro.PHU_HUYNH.equals(vaiTro);
    }
}
