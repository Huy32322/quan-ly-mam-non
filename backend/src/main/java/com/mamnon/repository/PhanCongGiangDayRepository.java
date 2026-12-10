package com.mamnon.repository;

import com.mamnon.entity.PhanCongGiangDay;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PhanCongGiangDayRepository extends JpaRepository<PhanCongGiangDay, Integer> {

    /** Ownership: giáo viên có được phân công vào lớp này không (chống IDOR). */
    boolean existsByLopHoc_MaLopAndGiaoVien_MaGiaoVien(Integer maLop, Integer maGiaoVien);

    @EntityGraph(attributePaths = {"lopHoc", "lopHoc.khoi", "lopHoc.namHoc"})
    List<PhanCongGiangDay> findByGiaoVien_MaGiaoVien(Integer maGiaoVien);

    @EntityGraph(attributePaths = {"giaoVien"})
    List<PhanCongGiangDay> findByLopHoc_MaLop(Integer maLop);
}
