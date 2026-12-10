package com.mamnon.repository;

import com.mamnon.entity.KhoiLop;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface KhoiLopRepository extends JpaRepository<KhoiLop, Integer> {

    List<KhoiLop> findAllByOrderByDoTuoiTuAsc();

    boolean existsByTenKhoi(String tenKhoi);

    boolean existsByTenKhoiAndMaKhoiNot(String tenKhoi, Integer maKhoi);
}
