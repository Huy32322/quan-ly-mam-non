package com.mamnon.dto.thucdon;

import com.mamnon.entity.ThucDon;

import java.time.LocalDate;
import java.util.List;

/** Thực đơn 1 ngày của 1 khối. canhBaoDiUng: từ khóa dị ứng của trẻ có trong món (chỉ có ở API phụ huynh). */
public record ThucDonDto(Integer maThucDon, LocalDate ngayApDung, Integer maKhoi, String tenKhoi, String buaSang,
                         String buaTrua, String buaXe, Integer tongCalo, String ghiChu, List<String> canhBaoDiUng) {

    public static ThucDonDto from(ThucDon t, List<String> canhBaoDiUng) {
        return new ThucDonDto(t.getMaThucDon(), t.getNgayApDung(), t.getKhoi().getMaKhoi(), t.getKhoi().getTenKhoi(),
                t.getBuaSang(), t.getBuaTrua(), t.getBuaXe(), t.getTongCalo(), t.getGhiChu(), canhBaoDiUng);
    }

    public static ThucDonDto from(ThucDon t) {
        return from(t, List.of());
    }
}
