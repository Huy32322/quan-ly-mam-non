package com.mamnon.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Cấu hình lưu ảnh (app.upload.*). */
@ConfigurationProperties(prefix = "app.upload")
public record UploadProperties(String thuMuc, Cloudinary cloudinary) {

    public record Cloudinary(String cloudName, String apiKey, String apiSecret, String thuMucGoc) {

        /** Chỉ dùng Cloudinary khi đủ cả 3 thông tin. */
        public boolean daCauHinh() {
            return coChu(cloudName) && coChu(apiKey) && coChu(apiSecret);
        }

        private static boolean coChu(String s) {
            return s != null && !s.isBlank();
        }
    }
}
