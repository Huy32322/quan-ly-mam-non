package com.mamnon.service;

import com.mamnon.common.exception.AppException;
import com.mamnon.dto.phuhuynh.ConCuaToiDto;
import com.mamnon.dto.phuhuynh.DiemDanhCuaConDto;
import com.mamnon.repository.DiemDanhRepository;
import com.mamnon.repository.TreEmRepository;
import com.mamnon.security.NguoiDungHienTai;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;
import java.util.List;

/** Phụ huynh: danh sách con, điểm danh của con (giao diện ở ngày 6). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PhuHuynhService {

    private final OwnershipService ownership;
    private final TreEmRepository treEmRepository;
    private final DiemDanhRepository diemDanhRepository;
    private final Clock clock;

    public List<ConCuaToiDto> conCuaToi(NguoiDungHienTai nd) {
        if (nd.maPhuHuynh() == null) {
            throw AppException.forbidden("Tài khoản không phải phụ huynh");
        }
        return treEmRepository.findWithLopByPhuHuynh_MaPhuHuynhOrderByNgaySinhAsc(nd.maPhuHuynh()).stream()
                .map(ConCuaToiDto::from).toList();
    }

    public List<DiemDanhCuaConDto> diemDanhThang(NguoiDungHienTai nd, Integer maTre, YearMonth thang) {
        ownership.phuHuynhCuaTre(nd, maTre);
        YearMonth t = thang == null ? YearMonth.now(clock) : thang;
        return diemDanhRepository.findByTreEm_MaTreAndNgayDiemDanhBetweenOrderByNgayDiemDanhAsc(
                maTre, t.atDay(1), t.atEndOfMonth()).stream().map(DiemDanhCuaConDto::from).toList();
    }
}
