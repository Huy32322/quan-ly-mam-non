package com.mamnon.event;

import java.util.List;

/**
 * Phát ra sau khi lưu thông báo nội bộ. Ngày 6 sẽ có listener
 * {@code @TransactionalEventListener(phase = AFTER_COMMIT)} đẩy qua WebSocket/STOMP
 * tới /user/{maTaiKhoan}/queue/thong-bao, để không đẩy thông báo của giao dịch bị rollback.
 */
public record ThongBaoDaTaoEvent(List<ThongBaoMoi> danhSach) {

    public record ThongBaoMoi(Integer maThongBao, Integer maNguoiNhan, String tieuDe, String loaiThongBao) {
    }
}
