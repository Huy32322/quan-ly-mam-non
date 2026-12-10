package com.mamnon.repository;

import com.mamnon.entity.GiaoDichThanhToan;
import com.mamnon.entity.TaiKhoan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface GiaoDichThanhToanRepository extends JpaRepository<GiaoDichThanhToan, Integer> {

    List<GiaoDichThanhToan> findByHoaDon_MaHoaDonOrderByThoiGianTaoDesc(Integer maHoaDon);

    List<GiaoDichThanhToan> findByTrangThaiGiaoDichOrderByThoiGianTaoAsc(String trangThai);

    /** Hóa đơn đã có giao dịch (bất kỳ trạng thái): chốt sổ lại không tính lại / không xóa những hóa đơn này. */
    @Query("select distinct g.hoaDon.maHoaDon from GiaoDichThanhToan g where g.hoaDon.maHoaDon in :dsHoaDon")
    Set<Integer> hoaDonCoGiaoDich(@Param("dsHoaDon") Collection<Integer> dsHoaDon);

    /**
     * [Sửa thiết kế 2] Xử lý giao dịch có điều kiện: chỉ dòng đang "Chờ xác nhận" mới được
     * chuyển sang "Đã xác nhận"/"Từ chối". Khi 2 Admin bấm cùng lúc, SQL Server khóa dòng,
     * lệnh thứ hai chờ rồi đọc lại trạng thái mới => trả về 0 dòng.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update GiaoDichThanhToan g
               set g.trangThaiGiaoDich = :trangThaiMoi, g.nguoiXacNhan = :nguoiXacNhan, g.thoiGianXacNhan = :thoiDiem
             where g.maGiaoDich = :maGiaoDich and g.trangThaiGiaoDich = :choXacNhan""")
    int xuLy(@Param("maGiaoDich") Integer maGiaoDich,
             @Param("choXacNhan") String choXacNhan,
             @Param("trangThaiMoi") String trangThaiMoi,
             @Param("nguoiXacNhan") TaiKhoan nguoiXacNhan,
             @Param("thoiDiem") LocalDateTime thoiDiem);
}
