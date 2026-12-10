package com.mamnon.job;

import com.mamnon.service.NhacHocPhiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Chạy nhắc hạn học phí theo lịch app.hoc-phi.cron-nhac-han (mặc định 8 giờ sáng mỗi ngày, giờ Việt Nam). */
@Slf4j
@Component
@RequiredArgsConstructor
public class NhacHocPhiJob {

    private final NhacHocPhiService nhacHocPhiService;

    @Scheduled(cron = "${app.hoc-phi.cron-nhac-han}", zone = "Asia/Ho_Chi_Minh")
    public void chay() {
        try {
            nhacHocPhiService.nhacHan();
        } catch (RuntimeException ex) {
            // Không để lỗi làm dừng lịch chạy các ngày sau
            log.error("Nhắc hạn học phí thất bại", ex);
        }
    }
}
