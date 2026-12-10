package com.mamnon.dto.suckhoe;

import java.time.LocalDate;

/** 1 trẻ trong bảng đo của lớp: lần đo gần nhất trước ngày đang xem và số đo của chính ngày đó (nếu có). */
public record DongSucKhoeDto(Integer maTre, String hoTen, String gioiTinh, LocalDate ngaySinh, String anhDaiDien,
                             long tuoiThang, SoDoDto lanTruoc, SoDoDto soDo) {
}
