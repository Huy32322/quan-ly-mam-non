package com.mamnon.repository;

import com.mamnon.entity.TreEm;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TreEmRepository extends JpaRepository<TreEm, Integer> {

    /** Ownership: phụ huynh có phải là người quản lý hồ sơ trẻ này không (chống IDOR). */
    boolean existsByMaTreAndPhuHuynh_MaPhuHuynh(Integer maTre, Integer maPhuHuynh);

    List<TreEm> findByPhuHuynh_MaPhuHuynh(Integer maPhuHuynh);

    List<TreEm> findByLopHienTai_MaLopAndTrangThaiHocOrderByHoTenAsc(Integer maLop, String trangThaiHoc);

    long countByLopHienTai_MaLopAndTrangThaiHoc(Integer maLop, String trangThaiHoc);

    // ------------------------------------------------------------------
    // [Sửa thiết kế 1] Xác định người nhận khi phát tán thông báo
    // (DISTINCT: phụ huynh có 2 con cùng phạm vi chỉ nhận 01 thông báo)
    // ------------------------------------------------------------------

    @Query("""
            select distinct t.phuHuynh.taiKhoan.maTaiKhoan from TreEm t
            where t.lopHienTai.maLop = :maLop and t.trangThaiHoc = :trangThaiHoc""")
    List<Integer> timTaiKhoanPhuHuynhTheoLop(@Param("maLop") Integer maLop,
                                            @Param("trangThaiHoc") String trangThaiHoc);

    @Query("""
            select distinct t.phuHuynh.taiKhoan.maTaiKhoan from TreEm t
            where t.lopHienTai.khoi.maKhoi = :maKhoi
              and t.lopHienTai.namHoc.dangHienHanh = true
              and t.trangThaiHoc = :trangThaiHoc""")
    List<Integer> timTaiKhoanPhuHuynhTheoKhoi(@Param("maKhoi") Integer maKhoi,
                                             @Param("trangThaiHoc") String trangThaiHoc);

    @Query("""
            select distinct t.phuHuynh.taiKhoan.maTaiKhoan from TreEm t
            where t.lopHienTai.namHoc.dangHienHanh = true and t.trangThaiHoc = :trangThaiHoc""")
    List<Integer> timTaiKhoanPhuHuynhToanTruong(@Param("trangThaiHoc") String trangThaiHoc);
}
