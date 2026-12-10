package com.mamnon.dto.thongbao;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.mamnon.entity.ThongBao;

import java.time.LocalDateTime;

/** Một thông báo trong hộp thư của người dùng (cũng là nội dung đẩy qua WebSocket). */
public record ThongBaoDto(Integer maThongBao, String tieuDe, String noiDung, String loaiThongBao, boolean daDoc,
                          @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime ngayTao) {

    public static ThongBaoDto from(ThongBao tb) {
        return new ThongBaoDto(tb.getMaThongBao(), tb.getTieuDe(), tb.getNoiDung(), tb.getLoaiThongBao(),
                Boolean.TRUE.equals(tb.getDaDoc()), tb.getNgayTao());
    }
}
