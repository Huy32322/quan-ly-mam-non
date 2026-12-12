package com.mamnon.email;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * app.email: người gửi và thư mục "hộp thư dev" (email ghi ra file khi chưa cấu hình SMTP).
 *
 * @param tu     địa chỉ người gửi, VD "Trường Mầm non Wish Angle &lt;no-reply@wishangle.test&gt;"
 * @param hopThu thư mục ghi email khi chưa có SMTP
 */
@ConfigurationProperties(prefix = "app.email")
public record EmailProperties(String tu, String hopThu) {
}
