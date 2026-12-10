package com.mamnon.repository;

import com.mamnon.entity.TreEm;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface TreEmRepository extends JpaRepository<TreEm, Integer> {

    /** Ownership: phụ huynh có phải là người quản lý hồ sơ trẻ này không (chống IDOR). */
    boolean existsByMaTreAndPhuHuynh_MaPhuHuynh(Integer maTre, Integer maPhuHuynh);

    List<TreEm> findByPhuHuynh_MaPhuHuynh(Integer maPhuHuynh);

    List<TreEm> findByLopHienTai_MaLopAndTrangThaiHocOrderByHoTenAsc(Integer maLop, String trangThaiHoc);

    long countByLopHienTai_MaLopAndTrangThaiHoc(Integer maLop, String trangThaiHoc);

    long countByLopHienTai_MaLop(Integer maLop);

    /** [maLop, số trẻ] của các lớp trong một năm học, chỉ tính trẻ theo trạng thái truyền vào. */
    @Query("""
            select t.lopHienTai.maLop, count(t) from TreEm t
            where t.lopHienTai.namHoc.maNamHoc = :maNamHoc and t.trangThaiHoc = :trangThaiHoc
            group by t.lopHienTai.maLop""")
    List<Object[]> demTheoLop(@Param("maNamHoc") Integer maNamHoc, @Param("trangThaiHoc") String trangThaiHoc);

    /** [maPhuHuynh, số con] */
    @Query("""
            select t.phuHuynh.maPhuHuynh, count(t) from TreEm t
            where t.phuHuynh.maPhuHuynh in :ids group by t.phuHuynh.maPhuHuynh""")
    List<Object[]> demConTheoPhuHuynh(@Param("ids") Collection<Integer> maPhuHuynh);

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
