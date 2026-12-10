package com.mamnon.repository;

import com.mamnon.entity.GiaoVien;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GiaoVienRepository extends JpaRepository<GiaoVien, Integer> {

    Optional<GiaoVien> findByTaiKhoan_MaTaiKhoan(Integer maTaiKhoan);
}
