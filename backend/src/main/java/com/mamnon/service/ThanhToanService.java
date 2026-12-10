package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import com.mamnon.entity.GiaoDichThanhToan;
import com.mamnon.repository.GiaoDichThanhToanRepository;
import com.mamnon.repository.HoaDonHocPhiRepository;
import com.mamnon.repository.TaiKhoanRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * [Sửa thiết kế 2] Duyệt thanh toán chống trùng, 3 lớp bảo vệ:
 * <ol>
 *   <li>Cập nhật có điều kiện giao dịch: chỉ dòng "Chờ xác nhận" mới được duyệt (khóa dòng của SQL Server
 *       làm request thứ hai nhận 0 dòng).</li>
 *   <li>Gạch nợ có điều kiện hóa đơn: chỉ khi chưa "Đã thanh toán"; nếu 0 dòng => ném lỗi => rollback cả bước 1.</li>
 *   <li>Chốt chặn CSDL: filtered UNIQUE index UX_GiaoDich_HoaDon_DaXacNhan (mỗi hóa đơn tối đa 01 giao dịch được duyệt).</li>
 * </ol>
 * Các luồng gửi minh chứng / thu tiền mặt / biên lai PDF sẽ bổ sung ở ngày 11.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ThanhToanService {

    private final GiaoDichThanhToanRepository giaoDichRepository;
    private final HoaDonHocPhiRepository hoaDonRepository;
    private final TaiKhoanRepository taiKhoanRepository;

    @Transactional
    public void xacNhanGiaoDich(Integer maGiaoDich, Integer maTaiKhoanAdmin) {
        GiaoDichThanhToan gd = giaoDichRepository.findById(maGiaoDich)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy giao dịch #" + maGiaoDich));
        Integer maHoaDon = gd.getHoaDon().getMaHoaDon();
        LocalDateTime now = LocalDateTime.now();

        // Thứ tự khóa luôn là: GiaoDich -> HoaDon (giống tuChoiGiaoDich) để tránh deadlock
        int soDongGiaoDich;
        try {
            soDongGiaoDich = giaoDichRepository.xuLy(maGiaoDich,
                    HangSo.TrangThaiGiaoDich.CHO_XAC_NHAN, HangSo.TrangThaiGiaoDich.DA_XAC_NHAN,
                    taiKhoanRepository.getReferenceById(maTaiKhoanAdmin), now);
        } catch (DataIntegrityViolationException ex) {
            // Chốt chặn CSDL UX_GiaoDich_HoaDon_DaXacNhan: hóa đơn đã có giao dịch khác được duyệt
            throw AppException.conflict("Hóa đơn #" + maHoaDon + " đã có giao dịch khác được xác nhận");
        }
        if (soDongGiaoDich == 0) {
            throw AppException.conflict("Giao dịch #" + maGiaoDich + " đã được xử lý trước đó");
        }

        int soDongHoaDon = hoaDonRepository.gachNo(maHoaDon, now, HangSo.TrangThaiHoaDon.DA_THANH_TOAN);
        if (soDongHoaDon == 0) {
            // Ném lỗi => @Transactional rollback luôn bước duyệt giao dịch ở trên
            throw AppException.conflict("Hóa đơn #" + maHoaDon + " đã được gạch nợ trước đó");
        }
        log.info("Admin #{} xác nhận giao dịch #{} - gạch nợ hóa đơn #{}", maTaiKhoanAdmin, maGiaoDich, maHoaDon);
    }

    @Transactional
    public void tuChoiGiaoDich(Integer maGiaoDich, Integer maTaiKhoanAdmin) {
        GiaoDichThanhToan gd = giaoDichRepository.findById(maGiaoDich)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy giao dịch #" + maGiaoDich));

        int soDong = giaoDichRepository.xuLy(maGiaoDich,
                HangSo.TrangThaiGiaoDich.CHO_XAC_NHAN, HangSo.TrangThaiGiaoDich.TU_CHOI,
                taiKhoanRepository.getReferenceById(maTaiKhoanAdmin), LocalDateTime.now());
        if (soDong == 0) {
            throw AppException.conflict("Giao dịch #" + maGiaoDich + " đã được xử lý trước đó");
        }
        // Trả hóa đơn về "Chưa thanh toán" để phụ huynh gửi lại minh chứng
        hoaDonRepository.chuyenTrangThai(gd.getHoaDon().getMaHoaDon(),
                HangSo.TrangThaiHoaDon.CHO_XAC_NHAN, HangSo.TrangThaiHoaDon.CHUA_THANH_TOAN);
    }
}
