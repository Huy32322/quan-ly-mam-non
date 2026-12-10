package com.mamnon.repository;

import com.mamnon.entity.SoLienLacNgay;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SoLienLacNgayRepository extends JpaRepository<SoLienLacNgay, Integer> {

    Optional<SoLienLacNgay> findByTreEm_MaTreAndNgayGhiNhan(Integer maTre, LocalDate ngay);

    List<SoLienLacNgay> findByTreEm_MaTreOrderByNgayGhiNhanDesc(Integer maTre);

    /** Sổ liên lạc 1 ngày của nhiều trẻ (UNIQUE MaTre + Ngay => mỗi trẻ tối đa 1 dòng), kèm giáo viên ghi. */
    @EntityGraph(attributePaths = {"giaoVien"})
    List<SoLienLacNgay> findByTreEm_MaTreInAndNgayGhiNhan(Collection<Integer> maTre, LocalDate ngay);

    /** Phụ huynh xem theo tháng, mới nhất trước. */
    @EntityGraph(attributePaths = {"giaoVien"})
    List<SoLienLacNgay> findByTreEm_MaTreAndNgayGhiNhanBetweenOrderByNgayGhiNhanDesc(Integer maTre, LocalDate tu, LocalDate den);

    /** Album của 1 trẻ: các ngày có ảnh, mới nhất trước. */
    List<SoLienLacNgay> findByTreEm_MaTreAndAlbumAnhJsonIsNotNullOrderByNgayGhiNhanDesc(Integer maTre);
}
