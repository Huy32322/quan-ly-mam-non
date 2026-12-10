package com.mamnon.repository;

import com.mamnon.entity.LopHoc;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LopHocRepository extends JpaRepository<LopHoc, Integer> {

    @EntityGraph(attributePaths = {"khoi", "namHoc"})
    List<LopHoc> findByNamHoc_MaNamHocOrderByKhoi_DoTuoiTuAscTenLopAsc(Integer maNamHoc);

    boolean existsByTenLopAndNamHoc_MaNamHoc(String tenLop, Integer maNamHoc);
}
