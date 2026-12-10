package com.mamnon.repository;

import com.mamnon.entity.DiemDanh;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DiemDanhRepository extends JpaRepository<DiemDanh, Integer> {

    Optional<DiemDanh> findByTreEm_MaTreAndNgayDiemDanh(Integer maTre, LocalDate ngay);

    List<DiemDanh> findByLopHoc_MaLopAndNgayDiemDanh(Integer maLop, LocalDate ngay);

    List<DiemDanh> findByTreEm_MaTreAndNgayDiemDanhBetweenOrderByNgayDiemDanhAsc(Integer maTre, LocalDate tu, LocalDate den);

    /** Bản ghi trong ngày của các trẻ (UNIQUE MaTre + Ngay nên mỗi trẻ tối đa 1 dòng), kèm người cập nhật. */
    @EntityGraph(attributePaths = {"nguoiCapNhat"})
    List<DiemDanh> findByTreEm_MaTreInAndNgayDiemDanh(Collection<Integer> maTre, LocalDate ngay);

    /** Bảng điểm danh tháng của lớp: theo lớp lưu trên bản ghi (giữ đúng lịch sử khi trẻ đã chuyển lớp). */
    @EntityGraph(attributePaths = {"treEm"})
    List<DiemDanh> findByLopHoc_MaLopAndNgayDiemDanhBetween(Integer maLop, LocalDate tu, LocalDate den);

    /** Số bản ghi theo lớp + trạng thái trong 1 ngày (thẻ "Lớp của tôi"). Trả [maLop, trangThai, count]. */
    @Query("""
            select d.lopHoc.maLop, d.trangThai, count(d) from DiemDanh d
            where d.lopHoc.maLop in :dsLop and d.ngayDiemDanh = :ngay
            group by d.lopHoc.maLop, d.trangThai""")
    List<Object[]> demTheoLopVaTrangThai(@Param("dsLop") Collection<Integer> dsLop, @Param("ngay") LocalDate ngay);
}
