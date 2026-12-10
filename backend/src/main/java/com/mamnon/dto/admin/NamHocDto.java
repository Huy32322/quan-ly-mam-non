package com.mamnon.dto.admin;

import com.mamnon.entity.NamHoc;

import java.time.LocalDate;

public record NamHocDto(Integer maNamHoc, String tenNamHoc, LocalDate ngayBatDau, LocalDate ngayKetThuc,
                        boolean dangHienHanh, long soLop) {

    public static NamHocDto from(NamHoc n, long soLop) {
        return new NamHocDto(n.getMaNamHoc(), n.getTenNamHoc(), n.getNgayBatDau(), n.getNgayKetThuc(),
                Boolean.TRUE.equals(n.getDangHienHanh()), soLop);
    }
}
