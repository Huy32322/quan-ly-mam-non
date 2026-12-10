package com.mamnon.realtime;

import com.mamnon.event.ThongBaoDaTaoEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Đẩy thông báo mới tới người nhận qua STOMP, CHỈ sau khi giao dịch lưu thông báo đã commit
 * (rollback => không đẩy). Người nhận đang offline thì thôi: lần sau mở app sẽ tải lại từ CSDL.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ThongBaoRealtimeListener {

    private final SimpMessagingTemplate messagingTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void khiCoThongBaoMoi(ThongBaoDaTaoEvent event) {
        for (ThongBaoDaTaoEvent.ThongBaoMoi moi : event.danhSach()) {
            try {
                messagingTemplate.convertAndSendToUser(String.valueOf(moi.maNguoiNhan()),
                        WebSocketConfig.HANG_DOI_THONG_BAO, moi.thongBao());
            } catch (RuntimeException e) {
                // Lỗi đẩy realtime không được làm hỏng nghiệp vụ đã commit.
                log.warn("Không đẩy được thông báo {} tới tài khoản {}: {}",
                        moi.thongBao().maThongBao(), moi.maNguoiNhan(), e.getMessage());
            }
        }
    }
}
