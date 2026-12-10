package com.mamnon.event;

import com.mamnon.dto.thongbao.ThongBaoDto;

import java.util.List;

/**
 * Phát ra (trong giao dịch) sau khi lưu thông báo có người nhận. {@code realtime.ThongBaoRealtimeListener}
 * nghe ở pha AFTER_COMMIT rồi đẩy qua STOMP tới /user/{maTaiKhoan}/queue/thong-bao:
 * giao dịch bị rollback thì không ai nhận được thông báo "ma".
 */
public record ThongBaoDaTaoEvent(List<ThongBaoMoi> danhSach) {

    public record ThongBaoMoi(Integer maNguoiNhan, ThongBaoDto thongBao) {
    }
}
