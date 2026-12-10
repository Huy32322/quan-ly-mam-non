package com.mamnon.service;

import com.mamnon.common.exception.AppException;
import com.mamnon.dto.phuhuynh.ConCuaToiDto;
import com.mamnon.dto.phuhuynh.DiemDanhCuaConDto;
import com.mamnon.entity.DiemDanh;
import com.mamnon.entity.TreEm;
import com.mamnon.repository.DiemDanhRepository;
import com.mamnon.repository.TreEmRepository;
import com.mamnon.security.NguoiDungHienTai;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Phụ huynh: danh sách con, điểm danh của con (trang chủ phụ huynh). */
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
        List<TreEm> dsCon = treEmRepository.findWithLopByPhuHuynh_MaPhuHuynhOrderByNgaySinhAsc(nd.maPhuHuynh());
        if (dsCon.isEmpty()) {
            return List.of();
        }
        Map<Integer, DiemDanh> homNay = diemDanhRepository.findByTreEm_MaTreInAndNgayDiemDanh(
                        dsCon.stream().map(TreEm::getMaTre).toList(), LocalDate.now(clock)).stream()
                .collect(Collectors.toMap(d -> d.getTreEm().getMaTre(), Function.identity()));
        return dsCon.stream().map(t -> ConCuaToiDto.from(t, homNay.get(t.getMaTre()))).toList();
    }

    public List<DiemDanhCuaConDto> diemDanhThang(NguoiDungHienTai nd, Integer maTre, YearMonth thang) {
        ownership.phuHuynhCuaTre(nd, maTre);
        YearMonth t = thang == null ? YearMonth.now(clock) : thang;
        return diemDanhRepository.findByTreEm_MaTreAndNgayDiemDanhBetweenOrderByNgayDiemDanhAsc(
                maTre, t.atDay(1), t.atEndOfMonth()).stream().map(DiemDanhCuaConDto::from).toList();
    }
}
