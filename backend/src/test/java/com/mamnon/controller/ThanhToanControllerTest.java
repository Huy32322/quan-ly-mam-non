package com.mamnon.controller;

import com.jayway.jsonpath.JsonPath;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Ngày 11: thanh toán học phí. Hóa đơn test tháng 1-2/2099 của bé Khang (con ph01), 1.700.000 đ.
 * Mọi dòng (giao dịch, thông báo) rollback sau mỗi test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ThanhToanControllerTest {

    private static final byte[] PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private Clock clock;

    private final Map<String, String> token = new HashMap<>();
    private Integer khang;
    private Integer conKhac;
    private Integer lop;
    private String maHs;
    private List<Integer> khoanThu;

    @BeforeEach
    void chuanBi() {
        Map<String, Object> t = jdbc.queryForMap(
                "SELECT MaTre, MaLopHienTai, MaHocSinh, MaPhuHuynh FROM TreEm WHERE HoTen = N'Nguyễn Minh Khang'");
        khang = (Integer) t.get("MaTre");
        lop = (Integer) t.get("MaLopHienTai");
        maHs = (String) t.get("MaHocSinh");
        conKhac = jdbc.queryForObject("SELECT TOP 1 MaTre FROM TreEm WHERE MaPhuHuynh = ? AND MaTre <> ?",
                Integer.class, t.get("MaPhuHuynh"), khang);
        khoanThu = jdbc.queryForList("SELECT TOP 2 MaKhoanThu FROM DanhMucKhoanThu ORDER BY MaKhoanThu", Integer.class);
    }

    private Integer taoHoaDon(int thang, String trangThai, LocalDate han) {
        Integer ma = jdbc.queryForObject("""
                INSERT INTO HoaDonHocPhi (MaTre, MaLop, Thang, Nam, SoNgayAnThucTe, TongTien, TrangThaiThanhToan, HanThanhToan)
                OUTPUT INSERTED.MaHoaDon VALUES (?, ?, ?, 2099, 0, 1700000, ?, ?)""",
                Integer.class, khang, lop, thang, trangThai, han);
        jdbc.update("""
                INSERT INTO ChiTietHoaDon (MaHoaDon, MaKhoanThu, SoLuong, DonGiaApDung, ThanhTien)
                VALUES (?, ?, 1, 1500000, 1500000), (?, ?, 1, 200000, 200000)""",
                ma, khoanThu.get(0), ma, khoanThu.get(1));
        return ma;
    }

    private Integer taoHoaDon() {
        return taoHoaDon(1, "Chưa thanh toán", LocalDate.now(clock).plusDays(10));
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

    private String urlPh(Integer maTre, Integer maHoaDon) {
        return "/api/phu-huynh/con/" + maTre + "/hoa-don/" + maHoaDon;
    }

    private ResultActions guiBienLai(Integer maHoaDon, byte[] anh) throws Exception {
        var req = multipart(urlPh(khang, maHoaDon) + "/bien-lai").param("ghiChu", "Chuyển từ tài khoản của mẹ");
        if (anh != null) {
            req.file(new MockMultipartFile("anh", "ck.png", "image/png", anh));
        }
        return goi("ph01", req, null);
    }

    private String trangThai(Integer maHoaDon) {
        entityManager.flush();
        return jdbc.queryForObject("SELECT TrangThaiThanhToan FROM HoaDonHocPhi WHERE MaHoaDon = ?", String.class, maHoaDon);
    }

    private int soThongBao(String taiKhoan, String tieuDeLike) {
        entityManager.flush();
        return jdbc.queryForObject("""
                SELECT COUNT(*) FROM ThongBao b JOIN TaiKhoan t ON t.MaTaiKhoan = b.MaNguoiNhan
                WHERE t.TenDangNhap = ? AND b.LoaiThongBao = 'HocPhi' AND b.TieuDe LIKE ?""",
                Integer.class, taiKhoan, tieuDeLike);
    }

    @Test
    void phuHuynh_XemVietQr_ChongIdor() throws Exception {
        Integer hd = taoHoaDon();
        String noiDung = "HP" + hd + " " + maHs.replaceAll("[^A-Za-z0-9]", "").toUpperCase() + " T1 2099";
        goi("ph01", get(urlPh(khang, hd) + "/thanh-toan"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.guiBienLaiDuoc").value(true))
                .andExpect(jsonPath("$.data.hoaDon.tongTien").value(1700000.0))
                .andExpect(jsonPath("$.data.chuyenKhoan.noiDung").value(noiDung))
                .andExpect(jsonPath("$.data.chuyenKhoan.anhQr").value(startsWith(
                        "https://img.vietqr.io/image/970422-0000123456789-compact2.png?amount=1700000&addInfo="
                                + noiDung.replace(" ", "%20") + "&accountName=TRUONG%20MAM%20NON%20HOA%20NANG")))
                .andExpect(jsonPath("$.data.dsGiaoDich", hasSize(0)));
        // Phụ huynh khác: 403; đúng phụ huynh nhưng hóa đơn không thuộc bé trên URL: 404
        goi("ph02", get(urlPh(khang, hd) + "/thanh-toan"), null).andExpect(status().isForbidden());
        goi("ph01", get(urlPh(conKhac, hd) + "/thanh-toan"), null).andExpect(status().isNotFound());
        goi("ph01", multipart(urlPh(conKhac, hd) + "/bien-lai")
                .file(new MockMultipartFile("anh", "a.png", "image/png", PNG)), null).andExpect(status().isNotFound());
    }

    @Test
    void guiBienLai_AdminTuChoi_GuiLai_XacNhan() throws Exception {
        Integer hd = taoHoaDon();
        guiBienLai(hd, null).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.anh").exists());
        guiBienLai(hd, "khong phai anh".getBytes()).andExpect(status().isBadRequest());

        // Dữ liệu demo có sẵn 1 biên lai chờ: so chênh lệch, không khẳng định số tổng
        int thongBaoTruoc = soThongBao("admin", "Biên lai học phí chờ xác nhận%");
        guiBienLai(hd, PNG)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hoaDon.trangThaiThanhToan").value("Chờ xác nhận"))
                .andExpect(jsonPath("$.data.guiBienLaiDuoc").value(false))
                .andExpect(jsonPath("$.data.dsGiaoDich[0].phuongThuc").value("ChuyenKhoan"))
                .andExpect(jsonPath("$.data.dsGiaoDich[0].anhMinhChung").value(startsWith("/uploads/bien-lai/")));
        assertThat(soThongBao("admin", "Biên lai học phí chờ xác nhận%")).isEqualTo(thongBaoTruoc + 1);
        guiBienLai(hd, PNG).andExpect(status().isConflict());

        String ds = goi("admin", get("/api/admin/hoc-phi/giao-dich/cho-duyet"), null)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<Integer> maGd = JsonPath.read(ds, "$.data[?(@.hoaDon.maHoaDon == %d)].giaoDich.maGiaoDich".formatted(hd));
        assertThat(maGd).hasSize(1);
        Integer gd1 = maGd.getFirst();
        goi("admin", get("/api/admin/hoc-phi/giao-dich/cho-duyet/dem"), null)
                .andExpect(jsonPath("$.data.soLuong").value(greaterThanOrEqualTo(1)));

        // Từ chối phải có lý do
        String url = "/api/admin/hoc-phi/giao-dich/";
        goi("admin", post(url + gd1 + "/tu-choi"), "{\"lyDo\":\" \"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.lyDo").exists());
        goi("admin", post(url + gd1 + "/tu-choi"), "{\"lyDo\":\"Số tiền không khớp\"}").andExpect(status().isOk());
        assertThat(trangThai(hd)).isEqualTo("Chưa thanh toán");
        assertThat(soThongBao("ph01", "Biên lai học phí tháng 1/2099%chưa được xác nhận")).isEqualTo(1);
        goi("admin", get("/api/admin/hoc-phi/hoa-don/" + hd + "/giao-dich"), null)
                .andExpect(jsonPath("$.data[0].trangThaiGiaoDich").value("Từ chối"))
                .andExpect(jsonPath("$.data[0].ghiChu").value("Chuyển từ tài khoản của mẹ | Từ chối: Số tiền không khớp"))
                .andExpect(jsonPath("$.data[0].nguoiXacNhan").value("admin"));

        // Gửi lại rồi được xác nhận; xác nhận lần 2 hoặc từ chối sau đó => 409
        guiBienLai(hd, PNG).andExpect(status().isOk()).andExpect(jsonPath("$.data.dsGiaoDich", hasSize(2)));
        Integer gd2 = JsonPath.read(goi("admin", get("/api/admin/hoc-phi/hoa-don/" + hd + "/giao-dich"), null)
                .andReturn().getResponse().getContentAsString(), "$.data[0].maGiaoDich");
        goi("admin", post(url + gd2 + "/xac-nhan"), null).andExpect(status().isOk());
        assertThat(trangThai(hd)).isEqualTo("Đã thanh toán");
        assertThat(soThongBao("ph01", "Đã nhận học phí tháng 1/2099%")).isEqualTo(1);
        goi("admin", post(url + gd2 + "/xac-nhan"), null).andExpect(status().isConflict());
        goi("admin", post(url + gd2 + "/tu-choi"), "{\"lyDo\":\"x\"}").andExpect(status().isConflict());
        goi("ph01", get(urlPh(khang, hd) + "/thanh-toan"), null)
                .andExpect(jsonPath("$.data.chuyenKhoan").value(nullValue()))
                .andExpect(jsonPath("$.data.hoaDon.ngayThanhToan").exists());
        goi("ph01", post(url + gd2 + "/xac-nhan"), null).andExpect(status().isForbidden());
    }

    @Test
    void thuTienMat_VaBienLaiPdf() throws Exception {
        Integer hd = taoHoaDon();
        goi("admin", get("/api/admin/hoc-phi/hoa-don/" + hd + "/bien-lai.pdf"), null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Hóa đơn chưa thanh toán nên chưa có biên lai"));

        goi("admin", post("/api/admin/hoc-phi/hoa-don/" + hd + "/tien-mat"), "{\"ghiChu\":\"Mẹ bé nộp tại văn phòng\"}")
                .andExpect(status().isOk());
        assertThat(trangThai(hd)).isEqualTo("Đã thanh toán");
        goi("admin", post("/api/admin/hoc-phi/hoa-don/" + hd + "/tien-mat"), null).andExpect(status().isConflict());

        byte[] pdf = goi("admin", get("/api/admin/hoc-phi/hoa-don/" + hd + "/bien-lai.pdf"), null)
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", startsWith("attachment; filename=\"bien-lai-BL")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
        String chu = new PdfTextExtractor(new PdfReader(pdf)).getTextFromPage(1);
        assertThat(chu).contains("BIÊN LAI THU HỌC PHÍ", "Nguyễn Minh Khang", "1.700.000 đ",
                "Một triệu bảy trăm nghìn đồng", "Tiền mặt tại văn phòng", "Mẹ bé nộp tại văn phòng");

        goi("ph01", get(urlPh(khang, hd) + "/bien-lai.pdf"), null)
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF));
        goi("ph02", get(urlPh(khang, hd) + "/bien-lai.pdf"), null).andExpect(status().isForbidden());

        // Đang có biên lai chờ duyệt thì không thu tiền mặt
        Integer hd2 = taoHoaDon(2, "Chưa thanh toán", LocalDate.now(clock).plusDays(10));
        guiBienLai(hd2, PNG).andExpect(status().isOk());
        goi("admin", post("/api/admin/hoc-phi/hoa-don/" + hd2 + "/tien-mat"), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("chờ xác nhận")));
    }

    @Test
    void nhacHan_SapDenHanVaQuaHan_KhongGuiTrungTrongNgay() throws Exception {
        LocalDate homNay = LocalDate.now(clock);
        taoHoaDon(1, "Chưa thanh toán", homNay.plusDays(3));
        taoHoaDon(2, "Chưa thanh toán", homNay.minusDays(1));
        taoHoaDon(3, "Chờ xác nhận", homNay.plusDays(3));
        taoHoaDon(4, "Chưa thanh toán", homNay.plusDays(5));

        goi("admin", post("/api/admin/hoc-phi/nhac-han"), null).andExpect(status().isOk());
        assertThat(soThongBao("ph01", "Nhắc hạn học phí tháng 1/2099%")).isEqualTo(1);
        assertThat(soThongBao("ph01", "Học phí tháng 2/2099%đã quá hạn")).isEqualTo(1);
        assertThat(soThongBao("ph01", "%tháng 3/2099%")).isZero();
        assertThat(soThongBao("ph01", "%tháng 4/2099%")).isZero();

        goi("admin", post("/api/admin/hoc-phi/nhac-han"), null).andExpect(status().isOk());
        assertThat(soThongBao("ph01", "Nhắc hạn học phí tháng 1/2099%")).isEqualTo(1);
        goi("gv01", post("/api/admin/hoc-phi/nhac-han"), null).andExpect(status().isForbidden());
    }
}
