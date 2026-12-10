package com.mamnon.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * "Hôm nay" của nhà trường luôn theo giờ Việt Nam, kể cả khi máy chủ deploy chạy UTC (Render, Azure).
 * Service lấy ngày giờ qua Clock này: LocalDate.now(clock), LocalTime.now(clock).
 */
@Configuration
public class ThoiGianConfig {

    public static final ZoneId MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");

    @Bean
    public Clock clock() {
        return Clock.system(MUI_GIO);
    }
}
