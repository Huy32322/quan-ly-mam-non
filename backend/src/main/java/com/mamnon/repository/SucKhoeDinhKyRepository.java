package com.mamnon.repository;

import com.mamnon.entity.SucKhoeDinhKy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface SucKhoeDinhKyRepository extends JpaRepository<SucKhoeDinhKy, Integer> {

    List<SucKhoeDinhKy> findByTreEm_MaTreOrderByNgayDoAsc(Integer maTre);

    List<SucKhoeDinhKy> findByTreEm_MaTreInAndNgayDo(Collection<Integer> maTre, LocalDate ngayDo);

    /** Các lần đo trước ngày truyền vào, mới nhất trước (lấy lần đo gần nhất của từng trẻ). */
    List<SucKhoeDinhKy> findByTreEm_MaTreInAndNgayDoLessThanOrderByNgayDoDesc(Collection<Integer> maTre, LocalDate ngayDo);
}
