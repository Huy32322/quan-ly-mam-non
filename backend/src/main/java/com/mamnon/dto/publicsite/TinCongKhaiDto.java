package com.mamnon.dto.publicsite;

import com.mamnon.entity.ThongBao;

import java.time.LocalDateTime;

public record TinCongKhaiDto(Integer maThongBao, String tieuDe, String noiDung, LocalDateTime ngayTao) {

    public static TinCongKhaiDto from(ThongBao tb) {
        return new TinCongKhaiDto(tb.getMaThongBao(), tb.getTieuDe(), tb.getNoiDung(), tb.getNgayTao());
    }
}
