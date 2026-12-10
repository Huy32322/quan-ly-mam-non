package com.mamnon.repository;

import com.mamnon.entity.LopHoc;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface LopHocRepository extends JpaRepository<LopHoc, Integer> {

    @EntityGraph(attributePaths = {"khoi", "namHoc"})
    List<LopHoc> findByNamHoc_MaNamHocOrderByKhoi_DoTuoiTuAscTenLopAsc(Integer maNamHoc);

    @EntityGraph(attributePaths = {"khoi", "namHoc"})
    Optional<LopHoc> findWithKhoiByMaLop(Integer maLop);

    boolean existsByTenLopAndNamHoc_MaNamHoc(String tenLop, Integer maNamHoc);

    boolean existsByTenLopAndNamHoc_MaNamHocAndMaLopNot(String tenLop, Integer maNamHoc, Integer maLop);

    boolean existsByNamHoc_MaNamHoc(Integer maNamHoc);

    boolean existsByKhoi_MaKhoi(Integer maKhoi);

    /** [maNamHoc, số lớp] */
    @Query("select l.namHoc.maNamHoc, count(l) from LopHoc l group by l.namHoc.maNamHoc")
    List<Object[]> demLopTheoNamHoc();
}
