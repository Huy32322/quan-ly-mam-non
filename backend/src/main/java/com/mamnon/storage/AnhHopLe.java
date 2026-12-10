package com.mamnon.storage;

import com.mamnon.common.exception.AppException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Ảnh đã qua kiểm tra. Nhận diện định dạng bằng NỘI DUNG file (magic bytes), không tin tên file hay
 * Content-Type do trình duyệt gửi lên: đổi đuôi một file HTML/EXE thành .png sẽ bị chặn.
 */
public record AnhHopLe(byte[] duLieu, String duoi, String contentType) {

    public static final long KICH_THUOC_TOI_DA = 5L * 1024 * 1024;

    public static AnhHopLe kiemTra(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw AppException.badRequest("Vui lòng chọn ảnh");
        }
        if (file.getSize() > KICH_THUOC_TOI_DA) {
            throw AppException.badRequest("Ảnh tối đa 5MB");
        }
        byte[] b;
        try {
            b = file.getBytes();
        } catch (IOException e) {
            throw AppException.badRequest("Không đọc được file ảnh");
        }
        return tuDuLieu(b);
    }

    static AnhHopLe tuDuLieu(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return new AnhHopLe(b, "jpg", "image/jpeg");
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return new AnhHopLe(b, "png", "image/png");
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return new AnhHopLe(b, "webp", "image/webp");
        }
        throw AppException.badRequest("Chỉ nhận ảnh JPG, PNG hoặc WEBP");
    }
}
