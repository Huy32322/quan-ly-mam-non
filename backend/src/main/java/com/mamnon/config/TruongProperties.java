package com.mamnon.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Thông tin nhà trường in trên biên lai học phí. */
@ConfigurationProperties(prefix = "app.truong")
public record TruongProperties(String ten, String diaChi, String soDienThoai) {
}
