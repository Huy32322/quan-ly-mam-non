package com.mamnon.repository;

import com.mamnon.entity.DanhMucKhoanThu;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DanhMucKhoanThuRepository extends JpaRepository<DanhMucKhoanThu, Integer> {

    List<DanhMucKhoanThu> findByDangApDungTrue();

    List<DanhMucKhoanThu> findAllByOrderByDangApDungDescLoaiTinhPhiAscMaKhoanThuAsc();

    boolean existsByTenKhoanThu(String tenKhoanThu);

    boolean existsByTenKhoanThuAndMaKhoanThuNot(String tenKhoanThu, Integer maKhoanThu);
}
