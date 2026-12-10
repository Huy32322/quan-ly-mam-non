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

    /**
     * Chốt sổ học phí: với mọi trẻ có điểm danh ở 1 trong các lớp trong khoảng ngày, trả số ngày điểm danh
     * theo TỪNG lớp (kể cả lớp ngoài danh sách, để biết trẻ học lớp nào nhiều nhất).
     * Trả [maTre, maLop, soNgayDiemDanh, soNgayAn, ngayCuoi].
     */
    @Query("""
            select d.treEm.maTre, d.lopHoc.maLop, count(d),
                   sum(case when d.coAnBanTru = true then 1 else 0 end), max(d.ngayDiemDanh)
            from DiemDanh d
            where d.ngayDiemDanh between :tu and :den
              and d.treEm.maTre in (select d2.treEm.maTre from DiemDanh d2
                                    where d2.lopHoc.maLop in :dsLop and d2.ngayDiemDanh between :tu and :den)
            group by d.treEm.maTre, d.lopHoc.maLop""")
    List<Object[]> thongKeThang(@Param("dsLop") Collection<Integer> dsLop, @Param("tu") LocalDate tu,
                                @Param("den") LocalDate den);

    /** Số bản ghi theo lớp + trạng thái trong 1 ngày (thẻ "Lớp của tôi"). Trả [maLop, trangThai, count]. */
    @Query("""
            select d.lopHoc.maLop, d.trangThai, count(d) from DiemDanh d
            where d.lopHoc.maLop in :dsLop and d.ngayDiemDanh = :ngay
            group by d.lopHoc.maLop, d.trangThai""")
    List<Object[]> demTheoLopVaTrangThai(@Param("dsLop") Collection<Integer> dsLop, @Param("ngay") LocalDate ngay);

    /** Dashboard: điểm danh 1 ngày theo lớp. Trả [maLop, trangThai, coAnBanTru, count]. */
    @Query("""
            select d.lopHoc.maLop, d.trangThai, d.coAnBanTru, count(d) from DiemDanh d
            where d.lopHoc.maLop in :dsLop and d.ngayDiemDanh = :ngay
            group by d.lopHoc.maLop, d.trangThai, d.coAnBanTru""")
    List<Object[]> thongKeNgayTheoLop(@Param("dsLop") Collection<Integer> dsLop, @Param("ngay") LocalDate ngay);

    /** Dashboard: số trẻ có mặt / số bản ghi điểm danh theo ngày. Trả [ngay, soCoMat, soBanGhi], ngày tăng dần. */
    @Query("""
            select d.ngayDiemDanh, sum(case when d.trangThai = :coMat then 1 else 0 end), count(d) from DiemDanh d
            where d.lopHoc.maLop in :dsLop and d.ngayDiemDanh between :tu and :den
            group by d.ngayDiemDanh order by d.ngayDiemDanh""")
    List<Object[]> chuyenCanTheoNgay(@Param("dsLop") Collection<Integer> dsLop, @Param("coMat") String coMat,
                                     @Param("tu") LocalDate tu, @Param("den") LocalDate den);
}
