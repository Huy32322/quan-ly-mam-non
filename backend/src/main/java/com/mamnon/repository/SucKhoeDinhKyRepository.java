package com.mamnon.repository;

import com.mamnon.entity.SucKhoeDinhKy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SucKhoeDinhKyRepository extends JpaRepository<SucKhoeDinhKy, Integer> {

    List<SucKhoeDinhKy> findByTreEm_MaTreOrderByNgayDoAsc(Integer maTre);
}
