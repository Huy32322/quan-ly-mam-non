package com.mamnon.controller;

import com.mamnon.common.ApiResponse;
import com.mamnon.common.HangSo;
import com.mamnon.dto.publicsite.KhoiLopDto;
import com.mamnon.dto.publicsite.TinCongKhaiDto;
import com.mamnon.repository.KhoiLopRepository;
import com.mamnon.repository.ThongBaoRepository;
import com.mamnon.service.TinTucService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** API công khai cho Trang chủ (không cần đăng nhập). */
@Validated
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

    private final KhoiLopRepository khoiLopRepository;
    private final ThongBaoRepository thongBaoRepository;
    private final TinTucService tinTucService;

    /** Chương trình học theo độ tuổi (Nhà trẻ, Mầm, Chồi, Lá). */
    @GetMapping("/khoi-lop")
    @Transactional(readOnly = true)
    public ApiResponse<List<KhoiLopDto>> danhSachKhoi() {
        return ApiResponse.ok(khoiLopRepository.findAllByOrderByDoTuoiTuAsc().stream().map(KhoiLopDto::from).toList());
    }

    /** Bảng tin & sự kiện chung (LoaiThongBao = ChungTruong), mới nhất trước. */
    @GetMapping("/tin-tuc")
    @Transactional(readOnly = true)
    public ApiResponse<List<TinCongKhaiDto>> tinTuc(@RequestParam(defaultValue = "6")
                                                    @Min(value = 1, message = "Số lượng tối thiểu là 1")
                                                    @Max(value = 50, message = "Số lượng tối đa là 50") int soLuong) {
        return ApiResponse.ok(thongBaoRepository
                .findByLoaiThongBaoOrderByNgayTaoDesc(HangSo.LoaiThongBao.CHUNG_TRUONG, PageRequest.of(0, soLuong))
                .stream().map(TinCongKhaiDto::from).toList());
    }

    /** Chi tiết 1 tin (chỉ tin công khai; mã của thông báo riêng tư trả 404). */
    @GetMapping("/tin-tuc/{maThongBao}")
    public ApiResponse<TinCongKhaiDto> chiTietTin(@PathVariable Integer maThongBao) {
        return ApiResponse.ok(tinTucService.chiTiet(maThongBao));
    }
}
