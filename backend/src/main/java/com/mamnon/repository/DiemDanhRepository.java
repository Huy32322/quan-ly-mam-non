package com.mamnon.repository;

import com.mamnon.entity.DiemDanh;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DiemDanhRepository extends JpaRepository<DiemDanh, Integer> {

    Optional<DiemDanh> findByTreEm_MaTreAndNgayDiemDanh(Integer maTre, LocalDate ngay);

    List<DiemDanh> findByLopHoc_MaLopAndNgayDiemDanh(Integer maLop, LocalDate ngay);

    List<DiemDanh> findByTreEm_MaTreAndNgayDiemDanhBetweenOrderByNgayDiemDanhAsc(Integer maTre, LocalDate tu, LocalDate den);
}
