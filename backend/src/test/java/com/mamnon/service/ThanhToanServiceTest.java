package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Kiểm thử [Sửa thiết kế 2] trên CSDL thật (cần SQL Server đang chạy + đã chạy 01, 02, 03 trong /database).
 * Dữ liệu test dùng Nam = 2099 và được xóa sau mỗi test.
 */
@SpringBootTest
class ThanhToanServiceTest {

    private static final int NAM_TEST = 2099;

    @Autowired
    private ThanhToanService thanhToanService;
    @Autowired
    private JdbcTemplate jdbc;

    private int maAdmin;
    private int maHoaDon;

    @BeforeEach
    void taoHoaDon() {
        xoaDuLieuTest();
        maAdmin = jdbc.queryForObject("SELECT MaTaiKhoan FROM TaiKhoan WHERE TenDangNhap = 'admin'", Integer.class);
        Integer[] treLop = jdbc.queryForObject(
                "SELECT TOP 1 MaTre, MaLopHienTai FROM TreEm ORDER BY MaTre",
                (rs, i) -> new Integer[]{rs.getInt(1), rs.getInt(2)});
        maHoaDon = jdbc.queryForObject("""
                INSERT INTO HoaDonHocPhi (MaTre, MaLop, Thang, Nam, SoNgayAnThucTe, TongTien, TrangThaiThanhToan, HanThanhToan)
                OUTPUT INSERTED.MaHoaDon VALUES (?, ?, 1, ?, 20, 2600000, N'Chờ xác nhận', '2099-01-15')""",
                Integer.class, treLop[0], treLop[1], NAM_TEST);
    }

    @AfterEach
    void xoaDuLieuTest() {
        jdbc.update("DELETE g FROM GiaoDichThanhToan g JOIN HoaDonHocPhi h ON h.MaHoaDon = g.MaHoaDon WHERE h.Nam = ?", NAM_TEST);
        jdbc.update("DELETE FROM HoaDonHocPhi WHERE Nam = ?", NAM_TEST);
        // Thông báo học phí gửi phụ huynh / Admin trong các test này (tiêu đề có "tháng 1/2099")
        jdbc.update("DELETE FROM ThongBao WHERE LoaiThongBao = 'HocPhi' AND TieuDe LIKE N'%tháng 1/2099%'");
    }

    private int taoGiaoDich(String phuongThuc) {
        return jdbc.queryForObject("""
                INSERT INTO GiaoDichThanhToan (MaHoaDon, PhuongThuc, SoTien, AnhMinhChung)
                OUTPUT INSERTED.MaGiaoDich VALUES (?, ?, 2600000, ?)""",
                Integer.class, maHoaDon, phuongThuc,
                HangSo.PhuongThucThanhToan.CHUYEN_KHOAN.equals(phuongThuc) ? "https://example.com/bienlai.jpg" : null);
    }

    private String trangThaiHoaDon() {
        return jdbc.queryForObject("SELECT TrangThaiThanhToan FROM HoaDonHocPhi WHERE MaHoaDon = ?", String.class, maHoaDon);
    }

    @Test
    void duyetThanhCong_GachNoVaLuuVetNguoiDuyet() {
        int gd = taoGiaoDich(HangSo.PhuongThucThanhToan.CHUYEN_KHOAN);

        thanhToanService.xacNhanGiaoDich(gd, maAdmin);

        assertThat(trangThaiHoaDon()).isEqualTo(HangSo.TrangThaiHoaDon.DA_THANH_TOAN);
        Integer nguoiDuyet = jdbc.queryForObject("SELECT NguoiXacNhan FROM GiaoDichThanhToan WHERE MaGiaoDich = ?", Integer.class, gd);
        assertThat(nguoiDuyet).isEqualTo(maAdmin);
    }

    @Test
    void duyetLanHai_CungGiaoDich_BiTuChoi409() {
        int gd = taoGiaoDich(HangSo.PhuongThucThanhToan.CHUYEN_KHOAN);
        thanhToanService.xacNhanGiaoDich(gd, maAdmin);

        assertThatThrownBy(() -> thanhToanService.xacNhanGiaoDich(gd, maAdmin))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void haiAdminBamDuyetCungLuc_ChiMotNguoiThanhCong() throws Exception {
        int gd = taoGiaoDich(HangSo.PhuongThucThanhToan.CHUYEN_KHOAN);
        int soLuong = 2;
        ExecutorService pool = Executors.newFixedThreadPool(soLuong);
        CountDownLatch xuatPhat = new CountDownLatch(1);
        List<Future<Boolean>> ketQua = new ArrayList<>();
        for (int i = 0; i < soLuong; i++) {
            ketQua.add(pool.submit(() -> {
                xuatPhat.await();
                try {
                    thanhToanService.xacNhanGiaoDich(gd, maAdmin);
                    return true;
                } catch (AppException ex) {
                    return false;
                }
            }));
        }
        xuatPhat.countDown();
        int thanhCong = 0;
        for (Future<Boolean> f : ketQua) {
            if (f.get(30, TimeUnit.SECONDS)) {
                thanhCong++;
            }
        }
        pool.shutdown();

        assertThat(thanhCong).isEqualTo(1);
        assertThat(trangThaiHoaDon()).isEqualTo(HangSo.TrangThaiHoaDon.DA_THANH_TOAN);
    }

    @Test
    void hoaDonDaGachNo_GiaoDichKhacKhongDuocDuyet_VaRollback() {
        int gdChuyenKhoan = taoGiaoDich(HangSo.PhuongThucThanhToan.CHUYEN_KHOAN);
        thanhToanService.xacNhanGiaoDich(gdChuyenKhoan, maAdmin);
        int gdTienMat = taoGiaoDich(HangSo.PhuongThucThanhToan.TIEN_MAT);

        assertThatThrownBy(() -> thanhToanService.xacNhanGiaoDich(gdTienMat, maAdmin))
                .isInstanceOf(AppException.class);

        // Bước 1 (duyệt giao dịch tiền mặt) phải bị rollback theo bước 2
        String trangThaiGd = jdbc.queryForObject("SELECT TrangThaiGiaoDich FROM GiaoDichThanhToan WHERE MaGiaoDich = ?",
                String.class, gdTienMat);
        assertThat(trangThaiGd).isEqualTo(HangSo.TrangThaiGiaoDich.CHO_XAC_NHAN);
    }

    @Test
    void tuChoi_TraHoaDonVeChuaThanhToan() {
        int gd = taoGiaoDich(HangSo.PhuongThucThanhToan.CHUYEN_KHOAN);

        thanhToanService.tuChoiGiaoDich(gd, maAdmin, "Ảnh mờ");

        assertThat(trangThaiHoaDon()).isEqualTo(HangSo.TrangThaiHoaDon.CHUA_THANH_TOAN);
        assertThatThrownBy(() -> thanhToanService.xacNhanGiaoDich(gd, maAdmin)).isInstanceOf(AppException.class);
    }
}
