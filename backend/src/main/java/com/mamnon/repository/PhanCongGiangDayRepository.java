package com.mamnon.repository;

import com.mamnon.entity.PhanCongGiangDay;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PhanCongGiangDayRepository extends JpaRepository<PhanCongGiangDay, Integer> {

    /** Ownership: giáo viên có được phân công vào lớp này không (chống IDOR). */
    boolean existsByLopHoc_MaLopAndGiaoVien_MaGiaoVien(Integer maLop, Integer maGiaoVien);

    @EntityGraph(attributePaths = {"lopHoc", "lopHoc.khoi", "lopHoc.namHoc"})
    List<PhanCongGiangDay> findByGiaoVien_MaGiaoVien(Integer maGiaoVien);

    @EntityGraph(attributePaths = {"giaoVien"})
    List<PhanCongGiangDay> findByLopHoc_MaLop(Integer maLop);

    @EntityGraph(attributePaths = {"giaoVien", "lopHoc"})
    List<PhanCongGiangDay> findByLopHoc_NamHoc_MaNamHoc(Integer maNamHoc);

    @EntityGraph(attributePaths = {"giaoVien", "lopHoc"})
    Optional<PhanCongGiangDay> findWithGiaoVienByMaPhanCong(Integer maPhanCong);

    /** Lớp đã có giáo viên chủ nhiệm chưa (index lọc UX_PhanCong_ChuNhiem là chốt chặn cuối). */
    @EntityGraph(attributePaths = {"giaoVien"})
    Optional<PhanCongGiangDay> findByLopHoc_MaLopAndVaiTroLop(Integer maLop, String vaiTroLop);

    /** Giáo viên đã chủ nhiệm lớp nào khác trong cùng năm học chưa. */
    @EntityGraph(attributePaths = {"lopHoc"})
    List<PhanCongGiangDay> findByGiaoVien_MaGiaoVienAndVaiTroLopAndLopHoc_NamHoc_MaNamHoc(
            Integer maGiaoVien, String vaiTroLop, Integer maNamHoc);

    /** Lớp của giáo viên trong năm học hiện hành (màn hình giáo viên). */
    @EntityGraph(attributePaths = {"lopHoc", "lopHoc.khoi", "lopHoc.namHoc"})
    @Query("""
            select p from PhanCongGiangDay p
            where p.giaoVien.maGiaoVien = :maGiaoVien and p.lopHoc.namHoc.dangHienHanh = true
            order by p.lopHoc.khoi.maKhoi desc, p.lopHoc.tenLop""")
    List<PhanCongGiangDay> lopCuaGiaoVienNamHienHanh(@Param("maGiaoVien") Integer maGiaoVien);

    /** Tài khoản các giáo viên phụ trách lớp (chủ nhiệm + phụ) - người nhận phản hồi của phụ huynh. */
    @Query("select p.giaoVien.taiKhoan.maTaiKhoan from PhanCongGiangDay p where p.lopHoc.maLop = :maLop")
    List<Integer> taiKhoanGiaoVienCuaLop(@Param("maLop") Integer maLop);

    /** Tài khoản giáo viên phụ trách các lớp của 1 khối trong năm học hiện hành (gửi thông báo theo khối). */
    @Query("""
            select distinct p.giaoVien.taiKhoan.maTaiKhoan from PhanCongGiangDay p
            where p.lopHoc.khoi.maKhoi = :maKhoi and p.lopHoc.namHoc.dangHienHanh = true""")
    List<Integer> taiKhoanGiaoVienTheoKhoi(@Param("maKhoi") Integer maKhoi);

    /** Các lớp giáo viên phụ trách trong năm học hiện hành (hiển thị ở danh sách giáo viên). */
    @EntityGraph(attributePaths = {"lopHoc"})
    @Query("""
            select p from PhanCongGiangDay p
            where p.giaoVien.maGiaoVien in :ids and p.lopHoc.namHoc.dangHienHanh = true
            order by p.lopHoc.tenLop""")
    List<PhanCongGiangDay> timTrongNamHienHanh(@Param("ids") Collection<Integer> maGiaoVien);
}
