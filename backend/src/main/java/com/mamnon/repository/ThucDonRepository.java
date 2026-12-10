package com.mamnon.repository;

import com.mamnon.entity.ThucDon;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ThucDonRepository extends JpaRepository<ThucDon, Integer> {

    @EntityGraph(attributePaths = "khoi")
    List<ThucDon> findByKhoi_MaKhoiAndNgayApDungBetweenOrderByNgayApDungAsc(Integer maKhoi, LocalDate tu, LocalDate den);

    @EntityGraph(attributePaths = "khoi")
    List<ThucDon> findByNgayApDungBetweenOrderByNgayApDungAsc(LocalDate tu, LocalDate den);

    Optional<ThucDon> findByNgayApDungAndKhoi_MaKhoi(LocalDate ngay, Integer maKhoi);

    @EntityGraph(attributePaths = "khoi")
    Optional<ThucDon> findChiTietByMaThucDon(Integer maThucDon);
}
