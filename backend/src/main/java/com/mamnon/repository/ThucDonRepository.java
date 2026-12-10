package com.mamnon.repository;

import com.mamnon.entity.ThucDon;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ThucDonRepository extends JpaRepository<ThucDon, Integer> {

    List<ThucDon> findByKhoi_MaKhoiAndNgayApDungBetweenOrderByNgayApDungAsc(Integer maKhoi, LocalDate tu, LocalDate den);
}
