package com.mamnon.repository;

import com.mamnon.entity.NamHoc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface NamHocRepository extends JpaRepository<NamHoc, Integer> {

    Optional<NamHoc> findByDangHienHanhTrue();

    List<NamHoc> findAllByOrderByNgayBatDauDesc();

    boolean existsByTenNamHoc(String tenNamHoc);

    boolean existsByTenNamHocAndMaNamHocNot(String tenNamHoc, Integer maNamHoc);

    /** Có năm học nào (khác năm đang sửa) chồng lấn khoảng [tu, den] không. */
    @Query("""
            select case when count(n) > 0 then true else false end from NamHoc n
            where n.ngayBatDau <= :den and n.ngayKetThuc >= :tu
              and (:boQua is null or n.maNamHoc <> :boQua)""")
    boolean coChongLan(@Param("tu") LocalDate tu, @Param("den") LocalDate den, @Param("boQua") Integer boQua);

    /**
     * Bước 1 khi đổi năm hiện hành: bỏ cờ của các năm khác TRƯỚC, rồi mới bật năm mới
     * (index lọc UX_NamHoc_HienHanh không cho 2 dòng DangHienHanh = 1 cùng lúc).
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update NamHoc n set n.dangHienHanh = false where n.dangHienHanh = true and n.maNamHoc <> :ma")
    int boHienHanhNamKhac(@Param("ma") Integer maNamHoc);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update NamHoc n set n.dangHienHanh = true where n.maNamHoc = :ma")
    int datHienHanh(@Param("ma") Integer maNamHoc);
}
