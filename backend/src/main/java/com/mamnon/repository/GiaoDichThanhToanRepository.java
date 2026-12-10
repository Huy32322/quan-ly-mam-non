package com.mamnon.repository;

import com.mamnon.entity.GiaoDichThanhToan;
import com.mamnon.entity.TaiKhoan;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface GiaoDichThanhToanRepository extends JpaRepository<GiaoDichThanhToan, Integer> {

    @EntityGraph(attributePaths = {"nguoiXacNhan"})
    List<GiaoDichThanhToan> findByHoaDon_MaHoaDonOrderByThoiGianTaoDesc(Integer maHoaDon);

    /** Hàng đợi duyệt của Admin (cũ trước), kèm hóa đơn + trẻ + phụ huynh. */
    @EntityGraph(attributePaths = {"hoaDon", "hoaDon.treEm", "hoaDon.treEm.phuHuynh", "hoaDon.treEm.phuHuynh.taiKhoan",
            "hoaDon.lopHoc", "hoaDon.chiTiet", "hoaDon.chiTiet.khoanThu"})
    List<GiaoDichThanhToan> findByTrangThaiGiaoDichOrderByThoiGianTaoAsc(String trangThai);

    long countByTrangThaiGiaoDich(String trangThai);

    /** Giao dịch đã xác nhận của hóa đơn (tối đa 1 nhờ UX_GiaoDich_HoaDon_DaXacNhan): in biên lai. */
    @EntityGraph(attributePaths = {"nguoiXacNhan"})
    Optional<GiaoDichThanhToan> findFirstByHoaDon_MaHoaDonAndTrangThaiGiaoDich(Integer maHoaDon, String trangThai);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update GiaoDichThanhToan g set g.ghiChu = :ghiChu where g.maGiaoDich = :maGiaoDich")
    int ghiChu(@Param("maGiaoDich") Integer maGiaoDich, @Param("ghiChu") String ghiChu);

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
