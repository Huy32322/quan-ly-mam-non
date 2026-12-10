package com.mamnon.repository;

import com.mamnon.entity.PhuHuynh;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PhuHuynhRepository extends JpaRepository<PhuHuynh, Integer> {

    Optional<PhuHuynh> findByTaiKhoan_MaTaiKhoan(Integer maTaiKhoan);

    @EntityGraph(attributePaths = "taiKhoan")
    Optional<PhuHuynh> findWithTaiKhoanByMaPhuHuynh(Integer maPhuHuynh);

    /** Tìm theo họ tên / tên đăng nhập / SĐT (collation CI: không phân biệt hoa thường). */
    @EntityGraph(attributePaths = "taiKhoan")
    @Query(value = """
            select p from PhuHuynh p join p.taiKhoan t
            where (:tuKhoa is null or p.hoTen like concat('%', :tuKhoa, '%')
                   or t.tenDangNhap like concat('%', :tuKhoa, '%') or t.soDienThoai like concat('%', :tuKhoa, '%'))
              and (:hoatDong is null or t.trangThai = :hoatDong)""",
            countQuery = """
            select count(p) from PhuHuynh p join p.taiKhoan t
            where (:tuKhoa is null or p.hoTen like concat('%', :tuKhoa, '%')
                   or t.tenDangNhap like concat('%', :tuKhoa, '%') or t.soDienThoai like concat('%', :tuKhoa, '%'))
              and (:hoatDong is null or t.trangThai = :hoatDong)""")
    Page<PhuHuynh> timKiem(@Param("tuKhoa") String tuKhoa, @Param("hoatDong") Boolean hoatDong, Pageable pageable);
}
