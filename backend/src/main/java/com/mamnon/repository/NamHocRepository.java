package com.mamnon.repository;

import com.mamnon.entity.NamHoc;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NamHocRepository extends JpaRepository<NamHoc, Integer> {

    Optional<NamHoc> findByDangHienHanhTrue();
}
