package com.mamnon.repository;

import com.mamnon.entity.ThongBao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface ThongBaoRepository extends JpaRepository<ThongBao, Integer> {

    /** Tin công khai cho trang chủ. */
    List<ThongBao> findByLoaiThongBaoOrderByNgayTaoDesc(String loaiThongBao, Pageable pageable);

    /** Hộp thư thông báo của 01 người (index IX_ThongBao_NguoiNhan_DaDoc). */
    Page<ThongBao> findByNguoiNhan_MaTaiKhoanOrderByNgayTaoDesc(Integer maTaiKhoan, Pageable pageable);

    long countByNguoiNhan_MaTaiKhoanAndDaDocFalse(Integer maTaiKhoan);

    /** Nhắc hạn học phí không gửi trùng trong ngày (tác vụ chạy lại khi khởi động lại máy chủ...). */
    boolean existsByNguoiNhan_MaTaiKhoanAndTieuDeAndNgayTaoGreaterThanEqual(Integer maTaiKhoan, String tieuDe,
                                                                          LocalDateTime tuLuc);

    long countByMaDotGui(UUID maDotGui);

    long countByMaDotGuiAndDaDocTrue(UUID maDotGui);

    /** Đánh dấu đã đọc: điều kiện MaNguoiNhan đảm bảo chỉ chủ thông báo mới đánh dấu được (chống IDOR). */
    @Modifying(clearAutomatically = true)
    @Query("update ThongBao t set t.daDoc = true where t.maThongBao = :maThongBao and t.nguoiNhan.maTaiKhoan = :maTaiKhoan")
    int danhDauDaDoc(@Param("maThongBao") Integer maThongBao, @Param("maTaiKhoan") Integer maTaiKhoan);

    @Modifying(clearAutomatically = true)
    @Query("update ThongBao t set t.daDoc = true where t.nguoiNhan.maTaiKhoan = :maTaiKhoan and t.daDoc = false")
    int danhDauTatCaDaDoc(@Param("maTaiKhoan") Integer maTaiKhoan);
}
