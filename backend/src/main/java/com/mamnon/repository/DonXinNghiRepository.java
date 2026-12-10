package com.mamnon.repository;

import com.mamnon.entity.DonXinNghi;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DonXinNghiRepository extends JpaRepository<DonXinNghi, Integer> {

    List<DonXinNghi> findByTreEm_MaTreOrderByNgayGuiDesc(Integer maTre);

    List<DonXinNghi> findByTreEm_LopHienTai_MaLopOrderByNgayGuiDesc(Integer maLop);

    /** Trẻ có đơn nghỉ ở trạng thái `trangThai` phủ ngày `ngay` (gợi ý "Vắng có phép" khi điểm danh). */
    @Query("""
            select distinct d.treEm.maTre from DonXinNghi d
            where d.treEm.maTre in :dsTre and d.trangThaiDuyet = :trangThai and :ngay between d.tuNgay and d.denNgay""")
    List<Integer> treCoDonNghi(@Param("dsTre") Collection<Integer> dsTre, @Param("trangThai") String trangThai,
                               @Param("ngay") LocalDate ngay);

    /** Đơn của các trẻ đang ở lớp (giáo viên xem), lọc trạng thái nếu có; mới gửi trước. */
    @EntityGraph(attributePaths = {"treEm", "phuHuynh", "phuHuynh.taiKhoan"})
    @Query("""
            select d from DonXinNghi d
            where d.treEm.lopHienTai.maLop = :maLop and (:trangThai is null or d.trangThaiDuyet = :trangThai)
            order by d.ngayGui desc""")
    List<DonXinNghi> cuaLop(@Param("maLop") Integer maLop, @Param("trangThai") String trangThai);

    long countByTreEm_LopHienTai_MaLopAndTrangThaiDuyet(Integer maLop, String trangThai);

    @EntityGraph(attributePaths = {"treEm", "treEm.lopHienTai", "treEm.lopHienTai.namHoc", "phuHuynh", "phuHuynh.taiKhoan"})
    Optional<DonXinNghi> findChiTietByMaDonNghi(Integer maDonNghi);

    /** Trùng khoảng ngày với đơn đang chờ / đã xác nhận của cùng trẻ. */
    boolean existsByTreEm_MaTreAndTrangThaiDuyetInAndTuNgayLessThanEqualAndDenNgayGreaterThanEqual(
            Integer maTre, Collection<String> trangThai, LocalDate denNgay, LocalDate tuNgay);

    /**
     * Chỉ đơn còn "Chờ duyệt" mới đổi được trạng thái. 2 giáo viên bấm cùng lúc: lệnh sau chờ khóa dòng rồi nhận 0 dòng.
     * (Cùng cách với GiaoDichThanhToanRepository.xuLy.)
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update DonXinNghi d set d.trangThaiDuyet = :moi where d.maDonNghi = :ma and d.trangThaiDuyet = :cho")
    int xuLy(@Param("ma") Integer maDonNghi, @Param("moi") String trangThaiMoi, @Param("cho") String choDuyet);

    /** Phụ huynh hủy đơn: chỉ xóa được khi còn "Chờ duyệt" (cô vừa duyệt xong thì nhận 0 dòng). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from DonXinNghi d where d.maDonNghi = :ma and d.trangThaiDuyet = :cho")
    int xoaNeuChoDuyet(@Param("ma") Integer maDonNghi, @Param("cho") String choDuyet);

    /** Dashboard: đơn theo trạng thái của trẻ trong các lớp. */
    long countByTreEm_LopHienTai_MaLopInAndTrangThaiDuyet(Collection<Integer> dsLop, String trangThai);
}
