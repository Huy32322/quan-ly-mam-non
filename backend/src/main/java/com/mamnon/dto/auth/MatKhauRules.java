package com.mamnon.dto.auth;

/** Độ dài mật khẩu: tối đa 72 vì BCrypt chỉ dùng 72 byte đầu. */
public final class MatKhauRules {

    public static final int TOI_THIEU = 6;
    public static final int TOI_DA = 72;
    public static final String DO_DAI_MSG = "Mật khẩu mới từ 6 đến 72 ký tự";

    private MatKhauRules() {
    }
}
