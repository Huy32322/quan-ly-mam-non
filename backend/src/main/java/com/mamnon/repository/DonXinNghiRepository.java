package com.mamnon.repository;

import com.mamnon.entity.DonXinNghi;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DonXinNghiRepository extends JpaRepository<DonXinNghi, Integer> {

    List<DonXinNghi> findByTreEm_MaTreOrderByNgayGuiDesc(Integer maTre);

    List<DonXinNghi> findByTreEm_LopHienTai_MaLopOrderByNgayGuiDesc(Integer maLop);
}
