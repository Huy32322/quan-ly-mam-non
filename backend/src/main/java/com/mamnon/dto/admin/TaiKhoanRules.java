package com.mamnon.dto.admin;

/** Quy tắc định dạng dùng chung cho các form tạo/sửa tài khoản. */
public final class TaiKhoanRules {

    /**
     * Bắt đầu bằng chữ cái: tên đăng nhập không bao giờ trùng dạng với một số điện thoại
     * (đăng nhập chấp nhận cả hai, nếu tên toàn chữ số có thể trùng SĐT của người khác).
     */
    public static final String TEN_DANG_NHAP = "^[a-zA-Z][a-zA-Z0-9._]{2,49}$";
    public static final String TEN_DANG_NHAP_MSG = "Tên đăng nhập 3-50 ký tự, bắt đầu bằng chữ cái, chỉ gồm chữ không dấu, số, dấu chấm, gạch dưới";

    public static final String SO_DIEN_THOAI = "^0\\d{9,10}$";
    public static final String SO_DIEN_THOAI_MSG = "Số điện thoại gồm 10-11 chữ số, bắt đầu bằng 0";

    public static final String GIOI_TINH = "^(Nam|Nữ)$";
    public static final String GIOI_TINH_MSG = "Giới tính phải là Nam hoặc Nữ";

    private TaiKhoanRules() {
    }
}
