package com.mamnon.repository;

import com.mamnon.entity.HoaDonHocPhi;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface HoaDonHocPhiRepository extends JpaRepository<HoaDonHocPhi, Integer> {

    @EntityGraph(attributePaths = {"treEm", "lopHoc", "chiTiet", "chiTiet.khoanThu"})
    List<HoaDonHocPhi> findByTreEm_MaTreOrderByNamDescThangDesc(Integer maTre);

    /** Hóa đơn 1 tháng của các lớp, kèm chi tiết (1 collection nên fetch join an toàn). */
    @EntityGraph(attributePaths = {"treEm", "lopHoc", "chiTiet", "chiTiet.khoanThu"})
    List<HoaDonHocPhi> findByThangAndNamAndLopHoc_MaLopIn(Integer thang, Integer nam, Collection<Integer> dsLop);

    /** Dùng cho tác vụ @Scheduled nhắc hạn (index IX_HoaDon_TrangThai_HanThanhToan). */
    List<HoaDonHocPhi> findByTrangThaiThanhToanInAndHanThanhToanBetween(List<String> trangThai, LocalDate tu, LocalDate den);

    /**
     * [Sửa thiết kế 2] Gạch nợ có điều kiện (compare-and-set):
     * chỉ cập nhật khi hóa đơn CHƯA ở trạng thái "Đã thanh toán".
     * Trả về số dòng bị ảnh hưởng: 0 nghĩa là đã có người gạch nợ trước -> phải rollback.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update HoaDonHocPhi h
               set h.trangThaiThanhToan = :daThanhToan, h.ngayThanhToan = :thoiDiem
             where h.maHoaDon = :maHoaDon and h.trangThaiThanhToan <> :daThanhToan""")
    int gachNo(@Param("maHoaDon") Integer maHoaDon,
               @Param("thoiDiem") LocalDateTime thoiDiem,
               @Param("daThanhToan") String daThanhToan);

    /** Chuyển trạng thái có điều kiện (VD: Chưa thanh toán -> Chờ xác nhận khi PH gửi minh chứng). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update HoaDonHocPhi h set h.trangThaiThanhToan = :trangThaiMoi
             where h.maHoaDon = :maHoaDon and h.trangThaiThanhToan = :trangThaiCu""")
    int chuyenTrangThai(@Param("maHoaDon") Integer maHoaDon,
                        @Param("trangThaiCu") String trangThaiCu,
                        @Param("trangThaiMoi") String trangThaiMoi);
}
