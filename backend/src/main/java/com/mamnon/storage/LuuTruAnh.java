package com.mamnon.storage;

/** Lưu ảnh và trả về URL để hiển thị. Hai cách cài đặt: Cloudinary (deploy) và thư mục cục bộ (dev). */
public interface LuuTruAnh {

    /**
     * @param anh     ảnh đã kiểm tra hợp lệ (AnhHopLe.kiemTra)
     * @param thuMuc  nhóm ảnh, VD "tre-em", "album"
     * @return URL ảnh (tuyệt đối với Cloudinary, dạng /uploads/... với lưu cục bộ)
     */
    String luu(AnhHopLe anh, String thuMuc);
}
