package com.mamnon.email;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Gửi email bất đồng bộ (@Async): API quên mật khẩu trả lời ngay, không chờ máy chủ SMTP. */
@Configuration
@EnableAsync
@EnableConfigurationProperties(EmailProperties.class)
public class EmailConfig {
}
