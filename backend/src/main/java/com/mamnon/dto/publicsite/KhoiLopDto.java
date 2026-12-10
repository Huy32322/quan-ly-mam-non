package com.mamnon.dto.publicsite;

import com.mamnon.entity.KhoiLop;

public record KhoiLopDto(Integer maKhoi, String tenKhoi, Integer doTuoiTu, Integer doTuoiDen) {

    public static KhoiLopDto from(KhoiLop k) {
        return new KhoiLopDto(k.getMaKhoi(), k.getTenKhoi(), k.getDoTuoiTu(), k.getDoTuoiDen());
    }
}
