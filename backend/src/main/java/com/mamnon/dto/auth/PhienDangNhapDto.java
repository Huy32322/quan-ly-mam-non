package com.mamnon.dto.auth;

/**
 * Phản hồi của /api/auth/login và /api/auth/refresh.
 * Refresh token KHÔNG nằm ở đây: được đặt trong cookie HttpOnly để JavaScript không đọc được.
 */
public record PhienDangNhapDto(String accessToken, long hetHanSauGiay, NguoiDungDto nguoiDung) {
}
