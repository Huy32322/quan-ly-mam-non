package com.mamnon.dto.admin;

import com.mamnon.entity.LopHoc;

import java.util.List;

/** siSo: số trẻ đang học trong lớp. giaoVien: phân công, chủ nhiệm đứng trước. */
public record LopHocDto(Integer maLop, String tenLop, Integer maKhoi, String tenKhoi, Integer maNamHoc, String tenNamHoc,
                        Integer siSoToiDa, long siSo, String phongHoc, List<PhanCongDto> giaoVien) {

    public static LopHocDto from(LopHoc l, long siSo, List<PhanCongDto> giaoVien) {
        return new LopHocDto(l.getMaLop(), l.getTenLop(), l.getKhoi().getMaKhoi(), l.getKhoi().getTenKhoi(),
                l.getNamHoc().getMaNamHoc(), l.getNamHoc().getTenNamHoc(),
                l.getSiSoToiDa(), siSo, l.getPhongHoc(), giaoVien);
    }
}
