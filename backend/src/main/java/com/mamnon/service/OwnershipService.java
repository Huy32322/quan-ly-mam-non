package com.mamnon.service;

import com.mamnon.common.exception.AppException;
import com.mamnon.repository.PhanCongGiangDayRepository;
import com.mamnon.repository.TreEmRepository;
import com.mamnon.security.NguoiDungHienTai;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Chống IDOR: giáo viên chỉ thao tác trên lớp được phân công, phụ huynh chỉ xem con mình.
 * Mọi API /api/giao-vien/** và /api/phu-huynh/** có mã lớp / mã trẻ trên URL phải gọi tới đây trước.
 * Lớp / trẻ không tồn tại cũng trả 403 như không có quyền, để không lộ mã nào đang tồn tại.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OwnershipService {

    private final PhanCongGiangDayRepository phanCongRepository;
    private final TreEmRepository treEmRepository;

    public void giaoVienPhuTrachLop(NguoiDungHienTai nd, Integer maLop) {
        if (nd.maGiaoVien() == null || maLop == null
                || !phanCongRepository.existsByLopHoc_MaLopAndGiaoVien_MaGiaoVien(maLop, nd.maGiaoVien())) {
            throw AppException.forbidden("Bạn không phụ trách lớp này");
        }
    }

    /** Giáo viên phụ trách lớp hiện tại của trẻ. */
    public void giaoVienPhuTrachTre(NguoiDungHienTai nd, Integer maTre) {
        if (nd.maGiaoVien() == null || maTre == null
                || !treEmRepository.giaoVienPhuTrachTre(maTre, nd.maGiaoVien())) {
            throw AppException.forbidden("Bạn không phụ trách trẻ này");
        }
    }

    public void phuHuynhCuaTre(NguoiDungHienTai nd, Integer maTre) {
        if (nd.maPhuHuynh() == null || maTre == null
                || !treEmRepository.existsByMaTreAndPhuHuynh_MaPhuHuynh(maTre, nd.maPhuHuynh())) {
            throw AppException.forbidden("Bạn chỉ xem được thông tin của con mình");
        }
    }
}
