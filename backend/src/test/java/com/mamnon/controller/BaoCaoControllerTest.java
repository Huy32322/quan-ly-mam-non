package com.mamnon.controller;

import com.jayway.jsonpath.JsonPath;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Ngày 13: dashboard admin + báo cáo Excel. Dashboard kiểm tra theo CHÊNH LỆCH trước / sau khi thêm dữ liệu
 * (không khẳng định số tổng toàn trường). Lớp demo "Lá 1" = MaLop 4 (gv01 chủ nhiệm). Rollback sau mỗi test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BaoCaoControllerTest {

    private static final int LA_1 = 4;

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private Clock clock;

    private final Map<String, String> token = new HashMap<>();

    private String tk(String dinhDanh) throws Exception {
        if (!token.containsKey(dinhDanh)) {
            MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"dinhDanh\":\"%s\",\"matKhau\":\"123456\"}".formatted(dinhDanh))).andReturn();
            token.put(dinhDanh, JsonPath.read(r.getResponse().getContentAsString(), "$.data.accessToken"));
        }
        return token.get(dinhDanh);
    }

    private ResultActions goi(String ai, String url) throws Exception {
        return mvc.perform(get(url).header("Authorization", "Bearer " + tk(ai)));
    }

    private String tongQuan() throws Exception {
        return goi("admin", "/api/admin/thong-ke/tong-quan").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private static long so(String json, String path) {
        Object v = JsonPath.read(json, path);
        if (v instanceof List<?> ds) {
            v = ds.getFirst();
        }
        return ((Number) v).longValue();
    }

    private static final String LOP = "$.data.diemDanh.dsLop[?(@.maLop == 4)].";

    @Test
    void tongQuan_DemDungTheoChenhLech_VaBatBienTongSo() throws Exception {
        LocalDate homNay = LocalDate.now(clock);
        // Cần 2 trẻ Lá 1 chưa điểm danh hôm nay; khi chạy demo có thể đã điểm danh thật (rollback sau test)
        jdbc.update("DELETE FROM DiemDanh WHERE MaLop = ? AND NgayDiemDanh = ?", LA_1, homNay);
        String truoc = tongQuan();

        // 2 trẻ Lá 1 chưa điểm danh hôm nay: 1 có mặt (ăn), 1 vắng có phép
        List<Integer> tre = jdbc.queryForList("""
                SELECT TOP 2 MaTre FROM TreEm WHERE MaLopHienTai = ? AND TrangThaiHoc = N'Đang học'
                  AND MaTre NOT IN (SELECT MaTre FROM DiemDanh WHERE NgayDiemDanh = ?) ORDER BY MaTre""",
                Integer.class, LA_1, homNay);
        assertThat(tre).hasSize(2);
        String themDiemDanh = """
                INSERT INTO DiemDanh (MaTre, MaLop, NgayDiemDanh, TrangThai, CoAnBanTru, NguoiCapNhat)
                SELECT ?, ?, ?, ?, ?, g.MaGiaoVien FROM GiaoVien g JOIN TaiKhoan t ON t.MaTaiKhoan = g.MaTaiKhoan
                WHERE t.TenDangNhap = 'gv01'""";
        jdbc.update(themDiemDanh, tre.get(0), LA_1, homNay, "Có mặt", true);
        jdbc.update(themDiemDanh, tre.get(1), LA_1, homNay, "Vắng có phép", false);

        // Hóa đơn tháng này của 1 trẻ, chưa thanh toán, đã quá hạn hôm qua
        Integer treHd = jdbc.queryForObject("""
                SELECT TOP 1 MaTre FROM TreEm WHERE MaLopHienTai = ? AND TrangThaiHoc = N'Đang học'
                  AND MaTre NOT IN (SELECT MaTre FROM HoaDonHocPhi WHERE Thang = ? AND Nam = ?) ORDER BY MaTre""",
                Integer.class, LA_1, homNay.getMonthValue(), homNay.getYear());
        jdbc.update("""
                INSERT INTO HoaDonHocPhi (MaTre, MaLop, Thang, Nam, SoNgayAnThucTe, TongTien, HanThanhToan)
                VALUES (?, ?, ?, ?, 0, 500000, ?)""",
                treHd, LA_1, homNay.getMonthValue(), homNay.getYear(), homNay.minusDays(1));
        // Đơn xin nghỉ chờ duyệt
        jdbc.update("""
                INSERT INTO DonXinNghi (MaTre, MaPhuHuynh, TuNgay, DenNgay, LyDo)
                SELECT MaTre, MaPhuHuynh, '2099-01-05', '2099-01-05', N'Test dashboard' FROM TreEm WHERE MaTre = ?""",
                treHd);

        String sau = tongQuan();
        assertThat(so(sau, LOP + "coMat")).isEqualTo(so(truoc, LOP + "coMat") + 1);
        assertThat(so(sau, LOP + "coAn")).isEqualTo(so(truoc, LOP + "coAn") + 1);
        assertThat(so(sau, LOP + "vangCoPhep")).isEqualTo(so(truoc, LOP + "vangCoPhep") + 1);
        assertThat(so(sau, LOP + "chuaDiemDanh")).isEqualTo(so(truoc, LOP + "chuaDiemDanh") - 2);
        assertThat(so(sau, "$.data.diemDanh.coMat")).isEqualTo(so(truoc, "$.data.diemDanh.coMat") + 1);
        assertThat(so(sau, "$.data.viec.donNghiChoDuyet")).isEqualTo(so(truoc, "$.data.viec.donNghiChoDuyet") + 1);
        assertThat(so(sau, "$.data.viec.hoaDonQuaHan")).isEqualTo(so(truoc, "$.data.viec.hoaDonQuaHan") + 1);
        assertThat(so(sau, "$.data.viec.tienQuaHan")).isEqualTo(so(truoc, "$.data.viec.tienQuaHan") + 500_000);
        // Học phí: 6 tháng, tháng cuối là tháng này
        assertThat(so(sau, "$.data.hocPhi[5].phaiThu")).isEqualTo(so(truoc, "$.data.hocPhi[5].phaiThu") + 500_000);
        assertThat(so(sau, "$.data.hocPhi[5].conLai")).isEqualTo(so(truoc, "$.data.hocPhi[5].conLai") + 500_000);
        assertThat(so(sau, "$.data.hocPhi[5].thang")).isEqualTo(homNay.getMonthValue());

        // Bất biến: tổng theo khối = trẻ đang học = đã phân loại thể chất + chưa đo; sĩ số = có mặt + vắng + chưa
        long treDangHoc = so(sau, "$.data.soLieu.treDangHoc");
        List<Number> theoKhoi = JsonPath.read(sau, "$.data.soLieu.theoKhoi[*].soTre");
        assertThat(theoKhoi.stream().mapToLong(Number::longValue).sum()).isEqualTo(treDangHoc);
        List<Number> theChat = JsonPath.read(sau, "$.data.theChat.ds[*].soTre");
        assertThat(theChat).hasSize(5);
        assertThat(theChat.stream().mapToLong(Number::longValue).sum() + so(sau, "$.data.theChat.soTreChuaDo"))
                .isEqualTo(treDangHoc);
        assertThat(so(sau, "$.data.diemDanh.siSo")).isEqualTo(treDangHoc);
        assertThat(so(sau, LOP + "siSo")).isEqualTo(so(sau, LOP + "coMat") + so(sau, LOP + "vangCoPhep")
                + so(sau, LOP + "vangKhongPhep") + so(sau, LOP + "chuaDiemDanh"));
        List<Number> tiLe = JsonPath.read(sau, "$.data.chuyenCan[*].tiLe");
        assertThat(tiLe).isNotEmpty().hasSizeLessThanOrEqualTo(20).allMatch(t -> t.doubleValue() >= 0 && t.doubleValue() <= 100);
        // Hôm nay đang điểm danh dở (vừa ghi 2 trẻ ở trên) => không nằm trong đường xu hướng
        List<String> ngayCc = JsonPath.read(sau, "$.data.chuyenCan[*].ngay");
        assertThat(ngayCc).allMatch(n -> LocalDate.parse(n).isBefore(homNay));
    }

    @Test
    void tongQuan_ChiAdmin() throws Exception {
        goi("gv01", "/api/admin/thong-ke/tong-quan").andExpect(status().isForbidden());
        goi("ph01", "/api/admin/thong-ke/tong-quan").andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/thong-ke/tong-quan")).andExpect(status().isUnauthorized());
    }

    @Test
    void xuatDiemDanhThang_KhopBangThang_KyHieuVaCotTong() throws Exception {
        String json = goi("gv01", "/api/giao-vien/lop/4/diem-danh/thang?thang=2026-11").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<Map<String, Object>> ds = JsonPath.read(json, "$.data.ds");

        MvcResult r = goi("admin", "/api/admin/bao-cao/diem-danh.xlsx?maLop=4&thang=2026-11")
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("diem-danh-la-1-2026-11.xlsx")))
                .andReturn();
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(r.getResponse().getContentAsByteArray()))) {
            Sheet s = wb.getSheetAt(0);
            assertThat(s.getRow(1).getCell(0).getStringCellValue()).isEqualTo("BẢNG ĐIỂM DANH THÁNG 11/2026");
            assertThat(s.getRow(4).getCell(3).getNumericCellValue()).isEqualTo(1);
            assertThat(s.getRow(5).getCell(3).getStringCellValue()).isEqualTo("CN"); // 01/11/2026 là chủ nhật
            int cotCoMat = 3 + 30;
            assertThat(s.getRow(4).getCell(cotCoMat).getStringCellValue()).isEqualTo("Có mặt");
            for (int i = 0; i < ds.size(); i++) {
                Row row = s.getRow(6 + i);
                assertThat(row.getCell(2).getStringCellValue()).startsWith((String) ds.get(i).get("hoTen"));
                long coMat = 0;
                long buaAn = 0;
                for (int c = 3; c < cotCoMat; c++) {
                    Cell o = row.getCell(c);
                    String v = o == null || o.getCellType() != CellType.STRING ? "" : o.getStringCellValue();
                    coMat += v.equals("x") || v.equals("o") ? 1 : 0;
                    buaAn += v.equals("x") ? 1 : 0;
                }
                assertThat(coMat).isEqualTo(((Number) ds.get(i).get("soCoMat")).longValue())
                        .isEqualTo((long) row.getCell(cotCoMat).getNumericCellValue());
                assertThat(buaAn).isEqualTo(((Number) ds.get(i).get("soBuaAn")).longValue());
            }
            assertThat(s.getRow(6 + ds.size()).getCell(0).getStringCellValue()).isEqualTo("Số trẻ có mặt");
        }

        // Giáo viên: chỉ lớp mình phụ trách; lớp không tồn tại -> 404 với admin
        goi("gv01", "/api/giao-vien/lop/4/diem-danh/thang.xlsx?thang=2026-11").andExpect(status().isOk());
        goi("gv01", "/api/giao-vien/lop/2/diem-danh/thang.xlsx?thang=2026-11").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
        goi("admin", "/api/admin/bao-cao/diem-danh.xlsx?maLop=999999&thang=2026-11").andExpect(status().isNotFound());
        goi("admin", "/api/admin/bao-cao/diem-danh.xlsx?maLop=4").andExpect(status().isBadRequest());
        goi("gv01", "/api/admin/bao-cao/diem-danh.xlsx?maLop=4&thang=2026-11").andExpect(status().isForbidden());
    }

    @Test
    void xuatDanhSachTre_CungBoLocVoiManHinh() throws Exception {
        String json = goi("admin", "/api/admin/tre-em?maLop=4&kichThuoc=100").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        int tongSo = JsonPath.read(json, "$.data.tongSo");
        String treDau = JsonPath.read(json, "$.data.items[0].hoTen");

        MvcResult r = goi("admin", "/api/admin/bao-cao/tre-em.xlsx?maLop=4")
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("danh-sach-tre-la-1.xlsx")))
                .andReturn();
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(r.getResponse().getContentAsByteArray()))) {
            Sheet s = wb.getSheetAt(0);
            assertThat(s.getRow(2).getCell(0).getStringCellValue()).contains("Lớp Lá 1", tongSo + " trẻ");
            assertThat(s.getRow(5).getCell(2).getStringCellValue()).isEqualTo(treDau);
            assertThat(s.getLastRowNum()).isEqualTo(4 + tongSo);
            assertThat(s.getRow(5).getCell(4).getLocalDateTimeCellValue()).isNotNull();
        }
        goi("admin", "/api/admin/bao-cao/tre-em.xlsx?trangThai=abc").andExpect(status().isBadRequest());
        goi("ph01", "/api/admin/bao-cao/tre-em.xlsx").andExpect(status().isForbidden());
    }
}
