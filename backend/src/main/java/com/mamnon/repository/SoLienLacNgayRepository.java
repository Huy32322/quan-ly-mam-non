package com.mamnon.repository;

import com.mamnon.entity.SoLienLacNgay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SoLienLacNgayRepository extends JpaRepository<SoLienLacNgay, Integer> {

    Optional<SoLienLacNgay> findByTreEm_MaTreAndNgayGhiNhan(Integer maTre, LocalDate ngay);

    List<SoLienLacNgay> findByTreEm_MaTreOrderByNgayGhiNhanDesc(Integer maTre);
}
