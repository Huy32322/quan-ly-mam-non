package com.mamnon.repository;

import com.mamnon.dto.thongbao.DotGuiDto;
import com.mamnon.entity.ThongBao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ThongBaoRepository extends JpaRepository<ThongBao, Integer> {

    /** Tin công khai cho trang chủ. */
    List<ThongBao> findByLoaiThongBaoOrderByNgayTaoDesc(String loaiThongBao, Pageable pageable);

    /** Quản lý tin trang chủ (admin), mới nhất trước theo Pageable. */
    Page<ThongBao> findByLoaiThongBao(String loaiThongBao, Pageable pageable);

    Optional<ThongBao> findByMaThongBaoAndLoaiThongBao(Integer maThongBao, String loaiThongBao);

    /** Lịch sử các đợt gửi (gom theo MaDotGui), mới nhất trước. loai null = mọi loại. */
    @Query(value = """
            select new com.mamnon.dto.thongbao.DotGuiDto(t.maDotGui, min(t.tieuDe), min(t.loaiThongBao), min(t.ngayTao),
                count(t), sum(case when t.daDoc = true then 1 else 0 end), min(l.tenLop), min(k.tenKhoi),
                sum(case when v.tenVaiTro = 'GiaoVien' then 1 else 0 end),
                sum(case when v.tenVaiTro = 'PhuHuynh' then 1 else 0 end), count(distinct t.tieuDe))
            from ThongBao t left join t.lopHoc l left join t.khoi k join t.nguoiNhan n join n.vaiTro v
            where t.maDotGui is not null and (:loai is null or t.loaiThongBao = :loai)
            group by t.maDotGui
            order by min(t.ngayTao) desc""",
            countQuery = """
            select count(distinct t.maDotGui) from ThongBao t
            where t.maDotGui is not null and (:loai is null or t.loaiThongBao = :loai)""")
    Page<DotGuiDto> dsDotGui(@Param("loai") String loai, Pageable pageable);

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
