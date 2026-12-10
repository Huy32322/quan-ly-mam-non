package com.mamnon.repository;

import com.mamnon.entity.TreEm;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TreEmRepository extends JpaRepository<TreEm, Integer> {

    /** Danh sách cho admin: lọc theo năm học / lớp / trạng thái, tìm theo tên trẻ, mã HS, tên hoặc SĐT phụ huynh. */
    @EntityGraph(attributePaths = {"lopHienTai", "lopHienTai.khoi", "lopHienTai.namHoc", "phuHuynh", "phuHuynh.taiKhoan"})
    @Query(value = """
            select t from TreEm t join t.lopHienTai l join t.phuHuynh p join p.taiKhoan tk
            where (:maNamHoc is null or l.namHoc.maNamHoc = :maNamHoc)
              and (:maLop is null or l.maLop = :maLop)
              and (:trangThai is null or t.trangThaiHoc = :trangThai)
              and (:tuKhoa is null or t.hoTen like concat('%', :tuKhoa, '%') or t.maHocSinh like concat('%', :tuKhoa, '%')
                   or p.hoTen like concat('%', :tuKhoa, '%') or tk.soDienThoai like concat('%', :tuKhoa, '%'))
            order by l.tenLop, t.hoTen, t.maTre""",
            countQuery = """
            select count(t) from TreEm t join t.lopHienTai l join t.phuHuynh p join p.taiKhoan tk
            where (:maNamHoc is null or l.namHoc.maNamHoc = :maNamHoc)
              and (:maLop is null or l.maLop = :maLop)
              and (:trangThai is null or t.trangThaiHoc = :trangThai)
              and (:tuKhoa is null or t.hoTen like concat('%', :tuKhoa, '%') or t.maHocSinh like concat('%', :tuKhoa, '%')
                   or p.hoTen like concat('%', :tuKhoa, '%') or tk.soDienThoai like concat('%', :tuKhoa, '%'))""")
    Page<TreEm> timKiem(@Param("maNamHoc") Integer maNamHoc, @Param("maLop") Integer maLop,
                        @Param("trangThai") String trangThai, @Param("tuKhoa") String tuKhoa, Pageable pageable);

    @EntityGraph(attributePaths = {"lopHienTai", "lopHienTai.khoi", "lopHienTai.namHoc", "phuHuynh", "phuHuynh.taiKhoan"})
    Optional<TreEm> findChiTietByMaTre(Integer maTre);

    @EntityGraph(attributePaths = {"lopHienTai", "lopHienTai.khoi", "lopHienTai.namHoc", "phuHuynh", "phuHuynh.taiKhoan"})
    List<TreEm> findChiTietByMaTreIn(Collection<Integer> maTre);

    /**
     * Số thứ tự lớn nhất của mã học sinh theo tiền tố (VD HS2026 -> 30 nếu đã có HS2026030).
     * UPDLOCK + HOLDLOCK giữ khóa trên khoảng mã đến hết transaction: hai admin tạo hồ sơ cùng lúc
     * sẽ lần lượt, không sinh trùng mã. So sánh theo SỐ (không theo chuỗi) để HS20261000 > HS2026999.
     */
    @Query(value = """
            SELECT MAX(TRY_CAST(SUBSTRING(MaHocSinh, LEN(:tienTo) + 1, 20) AS INT))
            FROM TreEm WITH (UPDLOCK, HOLDLOCK)
            WHERE MaHocSinh LIKE :tienTo + '%'""", nativeQuery = true)
    Integer soThuTuLonNhat(@Param("tienTo") String tienTo);

    long countByLopHienTai_MaLopAndTrangThaiHocAndMaTreNotIn(Integer maLop, String trangThaiHoc, Collection<Integer> boQua);

    /** Ownership: phụ huynh có phải là người quản lý hồ sơ trẻ này không (chống IDOR). */
    boolean existsByMaTreAndPhuHuynh_MaPhuHuynh(Integer maTre, Integer maPhuHuynh);

    /** Ownership: giáo viên có được phân công vào lớp hiện tại của trẻ không. */
    @Query("""
            select count(p) > 0 from PhanCongGiangDay p, TreEm t
            where t.maTre = :maTre and p.lopHoc = t.lopHienTai and p.giaoVien.maGiaoVien = :maGiaoVien""")
    boolean giaoVienPhuTrachTre(@Param("maTre") Integer maTre, @Param("maGiaoVien") Integer maGiaoVien);

    List<TreEm> findByPhuHuynh_MaPhuHuynh(Integer maPhuHuynh);

    /** Con của phụ huynh, kèm lớp hiện tại (màn hình phụ huynh). */
    @EntityGraph(attributePaths = {"lopHienTai", "lopHienTai.khoi", "lopHienTai.namHoc"})
    List<TreEm> findWithLopByPhuHuynh_MaPhuHuynhOrderByNgaySinhAsc(Integer maPhuHuynh);

    /** Trẻ đang học của lớp, kèm phụ huynh (danh sách lớp + điểm danh của giáo viên). */
    @EntityGraph(attributePaths = {"phuHuynh", "phuHuynh.taiKhoan"})
    List<TreEm> findWithPhuHuynhByLopHienTai_MaLopAndTrangThaiHoc(Integer maLop, String trangThaiHoc);

    List<TreEm> findByLopHienTai_MaLopAndTrangThaiHocOrderByHoTenAsc(Integer maLop, String trangThaiHoc);

    long countByLopHienTai_MaLopAndTrangThaiHoc(Integer maLop, String trangThaiHoc);

    long countByLopHienTai_MaLop(Integer maLop);

    /** [maLop, maTre] của trẻ theo trạng thái trong các lớp (sĩ số + trẻ chưa điểm danh khi chốt sổ học phí). */
    @Query("select t.lopHienTai.maLop, t.maTre from TreEm t where t.lopHienTai.maLop in :dsLop and t.trangThaiHoc = :trangThaiHoc")
    List<Object[]> maTreTheoLop(@Param("dsLop") Collection<Integer> dsLop, @Param("trangThaiHoc") String trangThaiHoc);

    /** [maLop, số trẻ] của các lớp trong một năm học, chỉ tính trẻ theo trạng thái truyền vào. */
    @Query("""
            select t.lopHienTai.maLop, count(t) from TreEm t
            where t.lopHienTai.namHoc.maNamHoc = :maNamHoc and t.trangThaiHoc = :trangThaiHoc
            group by t.lopHienTai.maLop""")
    List<Object[]> demTheoLop(@Param("maNamHoc") Integer maNamHoc, @Param("trangThaiHoc") String trangThaiHoc);

    /** [maPhuHuynh, số con] */
    @Query("""
            select t.phuHuynh.maPhuHuynh, count(t) from TreEm t
            where t.phuHuynh.maPhuHuynh in :ids group by t.phuHuynh.maPhuHuynh""")
    List<Object[]> demConTheoPhuHuynh(@Param("ids") Collection<Integer> maPhuHuynh);

    // ------------------------------------------------------------------
    // [Sửa thiết kế 1] Xác định người nhận khi phát tán thông báo
    // (DISTINCT: phụ huynh có 2 con cùng phạm vi chỉ nhận 01 thông báo)
    // ------------------------------------------------------------------

    @Query("""
            select distinct t.phuHuynh.taiKhoan.maTaiKhoan from TreEm t
            where t.lopHienTai.maLop = :maLop and t.trangThaiHoc = :trangThaiHoc""")
    List<Integer> timTaiKhoanPhuHuynhTheoLop(@Param("maLop") Integer maLop,
                                            @Param("trangThaiHoc") String trangThaiHoc);

    @Query("""
            select distinct t.phuHuynh.taiKhoan.maTaiKhoan from TreEm t
            where t.lopHienTai.khoi.maKhoi = :maKhoi
              and t.lopHienTai.namHoc.dangHienHanh = true
              and t.trangThaiHoc = :trangThaiHoc""")
    List<Integer> timTaiKhoanPhuHuynhTheoKhoi(@Param("maKhoi") Integer maKhoi,
                                             @Param("trangThaiHoc") String trangThaiHoc);

    @Query("""
            select distinct t.phuHuynh.taiKhoan.maTaiKhoan from TreEm t
            where t.lopHienTai.namHoc.dangHienHanh = true and t.trangThaiHoc = :trangThaiHoc""")
    List<Integer> timTaiKhoanPhuHuynhToanTruong(@Param("trangThaiHoc") String trangThaiHoc);
}
