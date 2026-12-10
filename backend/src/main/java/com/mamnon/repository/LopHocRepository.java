package com.mamnon.repository;

import com.mamnon.entity.LopHoc;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LopHocRepository extends JpaRepository<LopHoc, Integer> {

    @EntityGraph(attributePaths = {"khoi", "namHoc"})
    List<LopHoc> findByNamHoc_MaNamHocOrderByKhoi_DoTuoiTuAscTenLopAsc(Integer maNamHoc);

    @EntityGraph(attributePaths = {"khoi", "namHoc"})
    Optional<LopHoc> findWithKhoiByMaLop(Integer maLop);

    /**
     * Khóa dòng lớp (SQL Server: UPDLOCK, HOLDLOCK) trước khi đếm sĩ số rồi xếp trẻ: hai admin cùng thêm trẻ
     * vào chỗ trống cuối cùng thì người thứ hai phải chờ và sẽ thấy lớp đã đủ, không vượt sĩ số.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LopHoc l where l.maLop = :maLop")
    Optional<LopHoc> khoaDeXepTre(@Param("maLop") Integer maLop);

    /** Các lớp thuộc năm học có khoảng ngày giao với [tu, den] (chốt sổ học phí theo tháng). */
    @EntityGraph(attributePaths = {"khoi", "namHoc"})
    List<LopHoc> findByNamHoc_NgayBatDauLessThanEqualAndNamHoc_NgayKetThucGreaterThanEqualOrderByKhoi_DoTuoiTuAscTenLopAsc(
            LocalDate den, LocalDate tu);

    boolean existsByTenLopAndNamHoc_MaNamHoc(String tenLop, Integer maNamHoc);

    boolean existsByTenLopAndNamHoc_MaNamHocAndMaLopNot(String tenLop, Integer maNamHoc, Integer maLop);

    boolean existsByNamHoc_MaNamHoc(Integer maNamHoc);

    boolean existsByKhoi_MaKhoi(Integer maKhoi);

    /** [maNamHoc, số lớp] */
    @Query("select l.namHoc.maNamHoc, count(l) from LopHoc l group by l.namHoc.maNamHoc")
    List<Object[]> demLopTheoNamHoc();
}
