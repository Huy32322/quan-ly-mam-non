package com.mamnon.repository;

import com.mamnon.entity.ChiTietHoaDon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Set;

public interface ChiTietHoaDonRepository extends JpaRepository<ChiTietHoaDon, Integer> {

    List<ChiTietHoaDon> findByHoaDon_MaHoaDon(Integer maHoaDon);

    boolean existsByKhoanThu_MaKhoanThu(Integer maKhoanThu);

    /** Các khoản thu đã nằm trong hóa đơn (không được xóa). */
    @Query("select distinct c.khoanThu.maKhoanThu from ChiTietHoaDon c")
    Set<Integer> khoanThuDaDung();
}
