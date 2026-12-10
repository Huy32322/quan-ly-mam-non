package com.mamnon.repository;

import com.mamnon.entity.DonDanThuoc;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface DonDanThuocRepository extends JpaRepository<DonDanThuoc, Integer> {

    List<DonDanThuoc> findByTreEm_MaTreOrderByNgayApDungDesc(Integer maTre);

    List<DonDanThuoc> findByTreEm_LopHienTai_MaLopAndNgayApDung(Integer maLop, LocalDate ngay);
}
