package com.mamnon.repository;

import com.mamnon.entity.SucKhoeDinhKy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface SucKhoeDinhKyRepository extends JpaRepository<SucKhoeDinhKy, Integer> {

    List<SucKhoeDinhKy> findByTreEm_MaTreOrderByNgayDoAsc(Integer maTre);

    List<SucKhoeDinhKy> findByTreEm_MaTreInAndNgayDo(Collection<Integer> maTre, LocalDate ngayDo);

    /** Các lần đo trước ngày truyền vào, mới nhất trước (lấy lần đo gần nhất của từng trẻ). */
    List<SucKhoeDinhKy> findByTreEm_MaTreInAndNgayDoLessThanOrderByNgayDoDesc(Collection<Integer> maTre, LocalDate ngayDo);

    /** Dashboard: lần đo mới nhất của từng trẻ đang học trong các lớp truyền vào (kèm trẻ). */
    @Query("""
            select s from SucKhoeDinhKy s join fetch s.treEm t
            where t.lopHienTai.maLop in :dsLop and t.trangThaiHoc = :trangThaiHoc
              and s.ngayDo = (select max(s2.ngayDo) from SucKhoeDinhKy s2 where s2.treEm = t)""")
    List<SucKhoeDinhKy> lanDoMoiNhat(@Param("dsLop") Collection<Integer> dsLop,
                                     @Param("trangThaiHoc") String trangThaiHoc);
}
