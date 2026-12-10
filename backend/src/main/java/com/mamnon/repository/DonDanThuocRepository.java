package com.mamnon.repository;

import com.mamnon.entity.DonDanThuoc;
import com.mamnon.entity.GiaoVien;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DonDanThuocRepository extends JpaRepository<DonDanThuoc, Integer> {

    @EntityGraph(attributePaths = {"giaoVienXacNhan"})
    List<DonDanThuoc> findByTreEm_MaTreOrderByNgayApDungDescMaDonThuocDesc(Integer maTre);

    /** Đơn thuốc 1 ngày của các trẻ đang ở lớp (giáo viên xem). */
    @EntityGraph(attributePaths = {"treEm", "phuHuynh", "phuHuynh.taiKhoan", "giaoVienXacNhan"})
    List<DonDanThuoc> findByTreEm_LopHienTai_MaLopAndNgayApDungOrderByMaDonThuocAsc(Integer maLop, LocalDate ngay);

    @EntityGraph(attributePaths = {"treEm", "treEm.lopHienTai", "phuHuynh", "phuHuynh.taiKhoan", "giaoVienXacNhan"})
    Optional<DonDanThuoc> findChiTietByMaDonThuoc(Integer maDonThuoc);

    /** Xác nhận đã cho uống: chỉ từ "Chưa uống" (bấm 2 lần / 2 cô cùng bấm => lần sau nhận 0 dòng). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update DonDanThuoc d set d.trangThaiUong = :da, d.thoiGianChoUong = :luc, d.giaoVienXacNhan = :gv
            where d.maDonThuoc = :ma and d.trangThaiUong = :chua""")
    int xacNhanChoUong(@Param("ma") Integer maDonThuoc, @Param("da") String daChoUong, @Param("chua") String chuaUong,
                       @Param("luc") LocalDateTime luc, @Param("gv") GiaoVien gv);

    /** Phụ huynh hủy đơn: chỉ xóa được khi cô chưa cho uống. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from DonDanThuoc d where d.maDonThuoc = :ma and d.trangThaiUong = :chua")
    int xoaNeuChuaUong(@Param("ma") Integer maDonThuoc, @Param("chua") String chuaUong);

    /** Dashboard: đơn dặn thuốc của 1 ngày theo trạng thái, trong các lớp. */
    long countByTreEm_LopHienTai_MaLopInAndNgayApDungAndTrangThaiUong(Collection<Integer> dsLop, LocalDate ngay,
                                                                      String trangThai);
}
