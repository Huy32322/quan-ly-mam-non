package com.mamnon.storage;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Pattern;

/** Lưu ảnh vào thư mục cục bộ (dev / chưa cấu hình Cloudinary). Phục vụ lại qua /uploads/** (LuuTruConfig). */
@Slf4j
public class LocalLuuTruAnh implements LuuTruAnh {

    private static final Pattern TEN_THU_MUC = Pattern.compile("^[a-z0-9-]{1,30}$");

    private final Path goc;

    public LocalLuuTruAnh(Path goc) {
        this.goc = goc.toAbsolutePath().normalize();
        log.info("Chưa cấu hình Cloudinary: ảnh được lưu cục bộ tại {}", this.goc);
    }

    public Path getGoc() {
        return goc;
    }

    @Override
    public String luu(AnhHopLe anh, String thuMuc) {
        if (!TEN_THU_MUC.matcher(thuMuc).matches()) {
            throw new IllegalArgumentException("Tên thư mục ảnh không hợp lệ: " + thuMuc);
        }
        String ten = UUID.randomUUID() + "." + anh.duoi();
        try {
            Path dir = Files.createDirectories(goc.resolve(thuMuc));
            Files.write(dir.resolve(ten), anh.duLieu());
        } catch (IOException e) {
            throw new UncheckedIOException("Không ghi được ảnh", e);
        }
        return "/uploads/" + thuMuc + "/" + ten;
    }
}
