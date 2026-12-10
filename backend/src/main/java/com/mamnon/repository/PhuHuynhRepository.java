package com.mamnon.repository;

import com.mamnon.entity.PhuHuynh;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PhuHuynhRepository extends JpaRepository<PhuHuynh, Integer> {

    Optional<PhuHuynh> findByTaiKhoan_MaTaiKhoan(Integer maTaiKhoan);
}
