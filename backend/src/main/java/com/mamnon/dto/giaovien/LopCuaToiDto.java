package com.mamnon.dto.giaovien;

/** Thẻ lớp ở màn hình "Lớp của tôi": thông tin lớp + tình hình điểm danh hôm nay. */
public record LopCuaToiDto(Integer maLop, String tenLop, String tenKhoi, String tenNamHoc, String phongHoc,
                           String vaiTroLop, long siSo, Integer siSoToiDa,
                           long coMat, long vang, long chuaDiemDanh) {
}
