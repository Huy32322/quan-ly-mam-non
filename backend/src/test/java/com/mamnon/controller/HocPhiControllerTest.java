package com.mamnon.controller;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Ngày 10: khoản thu + chốt sổ học phí. Dùng năm học riêng "T2020-2021" (2 lớp A, B) nên không đụng dữ liệu demo;
 * mọi khoản thu thật tạm ngừng áp dụng, chỉ dùng 2 khoản thu test. Toàn bộ rollback sau mỗi test.
 * <ul>
 *   <li>T1: học lớp A ngày 01-02/10/2020 rồi chuyển sang B (05-09/10, 4 ngày có mặt + 1 ngày vắng)</li>
 *   <li>T2: lớp B, có mặt 01/10. T3: lớp B, chưa có ngày điểm danh nào.</li>
 * </ul>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class HocPhiControllerTest {

    private static final String URL = "/api/admin/hoc-phi";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private Clock clock;

    private final Map<String, String> token = new HashMap<>();
    private Integer lopA;
    private Integer lopB;
    private Integer t1;
    private Integer t2;
    private Integer tienAn;

    @BeforeEach
    void chuanBi() {
        Integer namHoc = jdbc.queryForObject("""
                INSERT INTO NamHoc (TenNamHoc, NgayBatDau, NgayKetThuc, DangHienHanh)
                OUTPUT INSERTED.MaNamHoc VALUES (N'T2020-2021', '2020-09-01', '2021-05-31', 0)""", Integer.class);
        lopA = taoLop("T Lớp A", namHoc);
        lopB = taoLop("T Lớp B", namHoc);
        Integer ph01 = jdbc.queryForObject("""
                SELECT p.MaPhuHuynh FROM PhuHuynh p JOIN TaiKhoan t ON t.MaTaiKhoan = p.MaTaiKhoan
                WHERE t.TenDangNhap = 'ph01'""", Integer.class);
        t1 = taoTre("T2020001", "T Bé Một", ph01);
        t2 = taoTre("T2020002", "T Bé Hai", ph01);
        taoTre("T2020003", "T Bé Ba", ph01);

        jdbc.update("UPDATE DanhMucKhoanThu SET DangApDung = 0");
        taoKhoanThu("T Học phí", "CoDinhThang", 1_000_000);
        tienAn = taoKhoanThu("T Tiền ăn", "TheoNgayAn", 30_000);

        diemDanh(t1, lopA, "2020-10-01", true);
        diemDanh(t1, lopA, "2020-10-02", true);
        for (int d = 5; d <= 8; d++) {
            diemDanh(t1, lopB, "2020-10-0" + d, true);
        }
        diemDanh(t1, lopB, "2020-10-09", false);
        diemDanh(t2, lopB, "2020-10-01", true);
    }

    private Integer taoLop(String ten, Integer namHoc) {
        return jdbc.queryForObject("""
                INSERT INTO LopHoc (TenLop, MaKhoi, MaNamHoc, SiSoToiDa) OUTPUT INSERTED.MaLop
                VALUES (?, 4, ?, 10)""", Integer.class, ten, namHoc);
    }

    private Integer taoTre(String maHs, String ten, Integer maPh) {
        return jdbc.queryForObject("""
                INSERT INTO TreEm (MaHocSinh, HoTen, NgaySinh, GioiTinh, MaPhuHuynh, MaLopHienTai)
                OUTPUT INSERTED.MaTre VALUES (?, ?, '2015-01-01', N'Nam', ?, ?)""", Integer.class, maHs, ten, maPh, lopB);
    }

    private Integer taoKhoanThu(String ten, String loai, long gia) {
        return jdbc.queryForObject("""
                INSERT INTO DanhMucKhoanThu (TenKhoanThu, LoaiTinhPhi, DonGia, DangApDung)
                OUTPUT INSERTED.MaKhoanThu VALUES (?, ?, ?, 1)""", Integer.class, ten, loai, gia);
    }

    private void diemDanh(Integer maTre, Integer maLop, String ngay, boolean coMat) {
        jdbc.update("""
                INSERT INTO DiemDanh (MaTre, MaLop, NgayDiemDanh, TrangThai, CoAnBanTru, NguoiCapNhat)
                SELECT ?, ?, ?, ?, ?, g.MaGiaoVien FROM GiaoVien g JOIN TaiKhoan t ON t.MaTaiKhoan = g.MaTaiKhoan
                WHERE t.TenDangNhap = 'gv01'""",
                maTre, maLop, ngay, coMat ? "Có mặt" : "Vắng không phép", coMat);
    }

    private String tk(String dinhDanh) throws Exception {
        if (!token.containsKey(dinhDanh)) {
            MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"dinhDanh\":\"%s\",\"matKhau\":\"123456\"}".formatted(dinhDanh))).andReturn();
            token.put(dinhDanh, JsonPath.read(r.getResponse().getContentAsString(), "$.data.accessToken"));
        }
        return token.get(dinhDanh);
    }

    private ResultActions goi(String ai, AbstractMockHttpServletRequestBuilder<?> req, String json) throws Exception {
        req.header("Authorization", "Bearer " + tk(ai));
        if (json != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(req);
    }

    private ResultActions chotSo(String json) throws Exception {
        return goi("admin", post(URL + "/chot-so"), json);
    }

    /** [SoNgayAnThucTe, TongTien, số dòng chi tiết] của hóa đơn tháng 10/2020. */
    private Object[] hoaDon(Integer maTre, Integer maLop) {
        entityManager.flush();
        return jdbc.queryForObject("""
                SELECT h.SoNgayAnThucTe, h.TongTien, (SELECT COUNT(*) FROM ChiTietHoaDon c WHERE c.MaHoaDon = h.MaHoaDon)
                FROM HoaDonHocPhi h WHERE h.MaTre = ? AND h.MaLop = ? AND h.Thang = 10 AND h.Nam = 2020""",
                (rs, i) -> new Object[]{rs.getInt(1), rs.getBigDecimal(2), rs.getInt(3)}, maTre, maLop);
    }

    @Test
    void chotSo_TachTheoLop_PhiCoDinhVaoLopHocNhieuNhat() throws Exception {
        chotSo("{\"thang\":10,\"nam\":2020}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soLop").value(2))
                .andExpect(jsonPath("$.data.soTaoMoi").value(3))
                .andExpect(jsonPath("$.data.soTreChuaDiemDanh").value(1))
                .andExpect(jsonPath("$.message").value(containsString("3 hóa đơn mới")));

        // T1 lớp A: chỉ tiền ăn 2 ngày; lớp B (5 ngày, 4 ngày ăn): học phí + tiền ăn
        assertThat(hoaDon(t1, lopA)).containsExactly(2, new BigDecimal("60000.00"), 1);
        assertThat(hoaDon(t1, lopB)).containsExactly(4, new BigDecimal("1120000.00"), 2);
        assertThat(hoaDon(t2, lopB)).containsExactly(1, new BigDecimal("1030000.00"), 2);
        // Hạn mặc định: 10/11/2020 đã qua => hôm nay + 7 ngày
        LocalDate han = jdbc.queryForObject("SELECT MAX(HanThanhToan) FROM HoaDonHocPhi WHERE Nam = 2020 AND Thang = 10",
                LocalDate.class);
        assertThat(han).isEqualTo(LocalDate.now(clock).plusDays(7));
        Integer soThu = jdbc.queryForObject("""
                SELECT COUNT(*) FROM ThongBao b JOIN TaiKhoan t ON t.MaTaiKhoan = b.MaNguoiNhan
                WHERE t.TenDangNhap = 'ph01' AND b.LoaiThongBao = 'HocPhi' AND b.TieuDe LIKE N'Học phí tháng 10/2020%'""",
                Integer.class);
        assertThat(soThu).isEqualTo(3);
    }

    @Test
    void chotLai_TinhLaiHoaDonChuaThu_GiuNguyenHoaDonDangChoXacNhan() throws Exception {
        chotSo("{\"thang\":10,\"nam\":2020}").andExpect(status().isOk());
        entityManager.flush();
        diemDanh(t2, lopB, "2020-10-02", true);
        jdbc.update("UPDATE HoaDonHocPhi SET TrangThaiThanhToan = N'Chờ xác nhận' WHERE MaTre = ? AND MaLop = ?", t1, lopA);
        entityManager.clear();

        chotSo("{\"thang\":10,\"nam\":2020,\"maLop\":%d}".formatted(lopB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soLop").value(1))
                .andExpect(jsonPath("$.data.soTaoMoi").value(0))
                .andExpect(jsonPath("$.data.soCapNhat").value(1))
                .andExpect(jsonPath("$.data.soKhongDoi").value(1));
        assertThat(hoaDon(t2, lopB)).containsExactly(2, new BigDecimal("1060000.00"), 2);

        // Chốt cả 2 lớp: hóa đơn lớp A đang chờ xác nhận thì giữ nguyên dù tiền ăn đổi giá
        jdbc.update("UPDATE DanhMucKhoanThu SET DonGia = 35000 WHERE MaKhoanThu = ?", tienAn);
        entityManager.clear();
        chotSo("{\"thang\":10,\"nam\":2020}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soGiuNguyen").value(1))
                .andExpect(jsonPath("$.data.soCapNhat").value(2));
        assertThat(hoaDon(t1, lopA)).containsExactly(2, new BigDecimal("60000.00"), 1);
        assertThat(hoaDon(t2, lopB)).containsExactly(2, new BigDecimal("1070000.00"), 2);

        // Điểm danh nhầm lớp đã sửa => hóa đơn chưa thu không còn căn cứ thì bị hủy
        jdbc.update("DELETE FROM DiemDanh WHERE MaTre = ?", t2);
        entityManager.clear();
        chotSo("{\"thang\":10,\"nam\":2020,\"maLop\":%d}".formatted(lopB))
                .andExpect(jsonPath("$.data.soHuy").value(1));
    }

    @Test
    void bangThang_TongHopTheoLop() throws Exception {
        chotSo("{\"thang\":10,\"nam\":2020}").andExpect(status().isOk());
        entityManager.flush();
        entityManager.clear();

        goi("admin", get(URL + "/hoa-don").param("thang", "10").param("nam", "2020").param("maLop", lopB + ""), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.chotDuoc").value(true))
                .andExpect(jsonPath("$.data.dsLop", hasSize(2)))
                .andExpect(jsonPath("$.data.dsLop[?(@.maLop == %d)].soHoaDon".formatted(lopB)).value(contains(2)))
                .andExpect(jsonPath("$.data.dsLop[?(@.maLop == %d)].tongPhaiThu".formatted(lopB)).value(contains(2150000.0)))
                .andExpect(jsonPath("$.data.dsLop[?(@.maLop == %d)].siSo".formatted(lopB)).value(contains(3)))
                .andExpect(jsonPath("$.data.ds", hasSize(2)))
                .andExpect(jsonPath("$.data.ds[0].hoTen").value("T Bé Hai"))
                .andExpect(jsonPath("$.data.ds[1].chiTiet[0].tenKhoanThu").value("T Học phí"))
                .andExpect(jsonPath("$.data.ds[1].chiTiet[1].soLuong").value(4))
                .andExpect(jsonPath("$.data.ds[1].quaHan").value(false));
    }

    @Test
    void chotSo_ThangKhongHopLe() throws Exception {
        LocalDate sau = LocalDate.now(clock).plusMonths(2);
        chotSo("{\"thang\":%d,\"nam\":%d}".formatted(sau.getMonthValue(), sau.getYear()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Chưa đến tháng")));
        chotSo("{\"thang\":7,\"nam\":2021}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("không thuộc năm học nào")));
        chotSo("{\"thang\":11,\"nam\":2026,\"maLop\":%d}".formatted(lopA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("T2020-2021")));
        chotSo("{\"thang\":13,\"nam\":2020}").andExpect(status().isBadRequest());
        chotSo("{\"thang\":10,\"nam\":2020,\"hanThanhToan\":\"2020-11-10\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Hạn thanh toán")));
        goi("gv01", post(URL + "/chot-so"), "{\"thang\":10,\"nam\":2020}").andExpect(status().isForbidden());
    }

    @Test
    void khoanThu_ThemSuaXoa() throws Exception {
        String moi = "{\"tenKhoanThu\":\"T  Phí  dã ngoại\",\"loaiTinhPhi\":\"CoDinhThang\",\"donGia\":250000}";
        int ma = JsonPath.read(goi("admin", post(URL + "/khoan-thu"), moi)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tenKhoanThu").value("T Phí dã ngoại"))
                .andExpect(jsonPath("$.data.dangApDung").value(true))
                .andReturn().getResponse().getContentAsString(), "$.data.maKhoanThu");
        goi("admin", post(URL + "/khoan-thu"), moi).andExpect(status().isConflict());
        goi("admin", post(URL + "/khoan-thu"), "{\"tenKhoanThu\":\"X\",\"loaiTinhPhi\":\"Khac\",\"donGia\":1.5}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.loaiTinhPhi").exists())
                .andExpect(jsonPath("$.errors.donGia").exists());
        goi("admin", get(URL + "/khoan-thu"), null)
                .andExpect(jsonPath("$.data[?(@.maKhoanThu == %d)].daSuDung".formatted(ma)).value(contains(false)));
        goi("admin", delete(URL + "/khoan-thu/" + ma), null).andExpect(status().isOk());

        // Đã nằm trong hóa đơn: không xóa, không đổi cách tính; vẫn đổi giá / ngừng áp dụng được
        chotSo("{\"thang\":10,\"nam\":2020}").andExpect(status().isOk());
        goi("admin", delete(URL + "/khoan-thu/" + tienAn), null).andExpect(status().isConflict());
        goi("admin", put(URL + "/khoan-thu/" + tienAn),
                "{\"tenKhoanThu\":\"T Tiền ăn\",\"loaiTinhPhi\":\"CoDinhThang\",\"donGia\":30000}")
                .andExpect(status().isBadRequest());
        goi("admin", put(URL + "/khoan-thu/" + tienAn),
                "{\"tenKhoanThu\":\"T Tiền ăn\",\"loaiTinhPhi\":\"TheoNgayAn\",\"donGia\":32000,\"dangApDung\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.daSuDung").value(true))
                .andExpect(jsonPath("$.data.dangApDung").value(false));
        goi("gv01", get(URL + "/khoan-thu"), null).andExpect(status().isForbidden());
    }

    @Test
    void xuatExcel_HoaDonThang_KhopBangHoaDon_PhiCoDinhTruocTienAn() throws Exception {
        chotSo("{\"thang\":10,\"nam\":2020}").andExpect(status().isOk());
        entityManager.flush();
        entityManager.clear();

        MvcResult r = goi("admin", get("/api/admin/bao-cao/hoa-don.xlsx?thang=10&nam=2020&maLop=" + lopB), null)
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", startsWith("application/vnd.openxmlformats")))
                .andExpect(header().string("Content-Disposition", containsString("hoa-don-2020-10-t-lop-b.xlsx")))
                .andReturn();
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(r.getResponse().getContentAsByteArray()))) {
            Sheet s = wb.getSheetAt(0);
            assertThat(s.getRow(1).getCell(0).getStringCellValue()).isEqualTo("HÓA ĐƠN HỌC PHÍ THÁNG 10/2020");
            Row dau = s.getRow(4);
            // 7 cột thông tin, rồi phí cố định trước tiền ăn, rồi tổng tiền
            assertThat(dau.getCell(7).getStringCellValue()).isEqualTo("T Học phí (đ)");
            assertThat(dau.getCell(8).getStringCellValue()).isEqualTo("T Tiền ăn (đ)");
            assertThat(dau.getCell(9).getStringCellValue()).isEqualTo("Tổng tiền (đ)");
            // Lớp B: T1 (học phí + 4 bữa) và T2 (học phí + 1 bữa)
            assertThat(s.getRow(5).getCell(3).getStringCellValue()).isEqualTo("T Bé Hai");
            assertThat(s.getRow(5).getCell(4).getStringCellValue()).isNotBlank();
            assertThat(s.getRow(6).getCell(3).getStringCellValue()).isEqualTo("T Bé Một");
            assertThat(s.getRow(6).getCell(8).getNumericCellValue()).isEqualTo(120_000);
            assertThat(s.getRow(6).getCell(9).getNumericCellValue()).isEqualTo(1_120_000);
            assertThat(s.getRow(6).getCell(10).getStringCellValue()).isEqualTo("Chưa thanh toán");
            Row tong = s.getRow(7);
            assertThat(tong.getCell(0).getStringCellValue()).isEqualTo("Tổng cộng");
            assertThat(tong.getCell(6).getNumericCellValue()).isEqualTo(5);
            assertThat(tong.getCell(7).getNumericCellValue()).isEqualTo(2_000_000);
            assertThat(tong.getCell(9).getNumericCellValue()).isEqualTo(2_150_000);

            Sheet tongHop = wb.getSheet("Tổng hợp theo lớp");
            assertThat(tongHop.getRow(5).getCell(0).getStringCellValue()).isEqualTo("T Lớp B");
            assertThat(tongHop.getRow(5).getCell(4).getNumericCellValue()).isEqualTo(2_150_000);
            assertThat(tongHop.getRow(6).getCell(0).getStringCellValue()).isEqualTo("Tổng cộng");
        }
        goi("admin", get("/api/admin/bao-cao/hoa-don.xlsx?thang=13&nam=2020"), null).andExpect(status().isBadRequest());
        goi("gv01", get("/api/admin/bao-cao/hoa-don.xlsx?thang=10&nam=2020"), null).andExpect(status().isForbidden());
    }

    @Test
    void phuHuynh_XemHocPhiCuaCon_ChongIdor() throws Exception {
        chotSo("{\"thang\":10,\"nam\":2020}").andExpect(status().isOk());
        entityManager.flush();
        entityManager.clear();

        goi("ph01", get("/api/phu-huynh/con/" + t1 + "/hoc-phi"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ds", hasSize(2)))
                .andExpect(jsonPath("$.data.tongConNo").value(1180000.0))
                .andExpect(jsonPath("$.data.ds[*].tenLop", containsInAnyOrder("T Lớp A", "T Lớp B")))
                .andExpect(jsonPath("$.data.ds[0].trangThaiThanhToan").value("Chưa thanh toán"));
        goi("ph02", get("/api/phu-huynh/con/" + t1 + "/hoc-phi"), null).andExpect(status().isForbidden());
    }
}
