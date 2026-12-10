package com.mamnon.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Học phí: cấu hình thanh toán / thông tin trường, bật @Scheduled cho tác vụ nhắc hạn (NhacHocPhiJob). */
@Configuration
@EnableScheduling
@EnableConfigurationProperties({ThanhToanProperties.class, TruongProperties.class})
public class HocPhiConfig {
}
