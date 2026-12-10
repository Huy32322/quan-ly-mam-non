package com.mamnon.repository;

import com.mamnon.entity.GiaoVien;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface GiaoVienRepository extends JpaRepository<GiaoVien, Integer> {

    Optional<GiaoVien> findByTaiKhoan_MaTaiKhoan(Integer maTaiKhoan);

    @EntityGraph(attributePaths = "taiKhoan")
    Optional<GiaoVien> findWithTaiKhoanByMaGiaoVien(Integer maGiaoVien);

    /** Tìm theo họ tên / tên đăng nhập / SĐT (collation CI: không phân biệt hoa thường). */
    @EntityGraph(attributePaths = "taiKhoan")
    @Query(value = """
            select g from GiaoVien g join g.taiKhoan t
            where (:tuKhoa is null or g.hoTen like concat('%', :tuKhoa, '%')
                   or t.tenDangNhap like concat('%', :tuKhoa, '%') or t.soDienThoai like concat('%', :tuKhoa, '%'))
              and (:hoatDong is null or t.trangThai = :hoatDong)""",
            countQuery = """
            select count(g) from GiaoVien g join g.taiKhoan t
            where (:tuKhoa is null or g.hoTen like concat('%', :tuKhoa, '%')
                   or t.tenDangNhap like concat('%', :tuKhoa, '%') or t.soDienThoai like concat('%', :tuKhoa, '%'))
              and (:hoatDong is null or t.trangThai = :hoatDong)""")
    Page<GiaoVien> timKiem(@Param("tuKhoa") String tuKhoa, @Param("hoatDong") Boolean hoatDong, Pageable pageable);
}
