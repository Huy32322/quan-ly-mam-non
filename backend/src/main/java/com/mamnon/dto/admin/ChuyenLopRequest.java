package com.mamnon.dto.admin;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Chuyển lớp (cùng năm học) hoặc lên lớp (sang lớp của năm học mới) cho nhiều trẻ một lúc. */
public record ChuyenLopRequest(
        @NotEmpty(message = "Vui lòng chọn trẻ") @Size(max = 200, message = "Tối đa 200 trẻ mỗi lần") List<Integer> dsMaTre,
        @NotNull(message = "Vui lòng chọn lớp đích") Integer maLopDich,
        Boolean boQuaCanhBaoTuoi) {

    /** Không gửi = chưa xác nhận (Jackson 3 báo lỗi nếu thiếu giá trị cho kiểu boolean nguyên thủy). */
    public ChuyenLopRequest {
        boQuaCanhBaoTuoi = Boolean.TRUE.equals(boQuaCanhBaoTuoi);
    }
}
