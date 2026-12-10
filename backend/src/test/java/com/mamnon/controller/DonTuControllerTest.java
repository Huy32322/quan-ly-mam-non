package com.mamnon.controller;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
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

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Ngày 8: đơn xin nghỉ (xác nhận => điểm danh "Vắng có phép", không ăn) + đơn dặn thuốc.
 * Bé Khang (con ph01, lớp Lá 1 - gv01 chủ nhiệm). Dòng CSDL rollback; ảnh đơn thuốc xóa ở @AfterEach.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DonTuControllerTest {

    private static final byte[] PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==");
    private static final String KHANG = "Nguyễn Minh Khang";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private Clock clock;

    private final Map<String, String> token = new HashMap<>();
    private final List<String> anhDaTao = new ArrayList<>();
    private LocalDate homNay;
    private Integer lopLa1;
    private Integer lopChoi1;
    private Integer khang;
    private Integer gv01;

    @BeforeEach
    void chuanBi() {
        homNay = LocalDate.now(clock);
        lopLa1 = maLop("Lá 1");
        lopChoi1 = maLop("Chồi 1");
        khang = jdbc.queryForObject("SELECT MaTre FROM TreEm WHERE HoTen = N'" + KHANG + "'", Integer.class);
        gv01 = jdbc.queryForObject("""
                SELECT g.MaGiaoVien FROM GiaoVien g JOIN TaiKhoan t ON t.MaTaiKhoan = g.MaTaiKhoan
                WHERE t.TenDangNhap = 'gv01'""", Integer.class);
        // Bắt đầu sạch (máy dev có thể đã bấm thử) - rollback sau test
        jdbc.update("DELETE FROM DonXinNghi WHERE MaTre = ?", khang);
        jdbc.update("DELETE FROM DonDanThuoc WHERE MaTre = ?", khang);
        jdbc.update("DELETE FROM DiemDanh WHERE MaTre = ? AND NgayDiemDanh >= ?", khang, homNay);
    }

    @AfterEach
    void xoaAnh() throws Exception {
        for (String url : anhDaTao) {
            Files.deleteIfExists(Path.of("uploads", url.substring("/uploads/".length())));
        }
    }

    private Integer maLop(String ten) {
        return jdbc.queryForObject("""
                SELECT l.MaLop FROM LopHoc l JOIN NamHoc n ON n.MaNamHoc = l.MaNamHoc
                WHERE l.TenLop = ? AND n.DangHienHanh = 1""", Integer.class, ten);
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

    private String urlNghi() {
        return "/api/phu-huynh/con/" + khang + "/don-nghi";
    }

    private String urlThuoc() {
        return "/api/phu-huynh/con/" + khang + "/don-thuoc";
    }

    private ResultActions xinNghi(String ai, LocalDate tu, LocalDate den, String lyDo) throws Exception {
        return goi(ai, post(urlNghi()), """
                {"tuNgay":"%s","denNgay":"%s","lyDo":"%s"}""".formatted(tu, den, lyDo));
    }

    private Integer taoDonNghi(LocalDate tu, LocalDate den) throws Exception {
        String body = xinNghi("ph01", tu, den, "Bé bị sốt").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.maDonNghi");
    }

    private ResultActions xuLy(String ai, Integer lop, Integer maDon, String trangThai, String ghiChu) throws Exception {
        return goi(ai, patch("/api/giao-vien/lop/" + lop + "/don-nghi/" + maDon), """
                {"trangThai":"%s","ghiChu":"%s"}""".formatted(trangThai, ghiChu));
    }

    private ResultActions danThuoc(String ai, LocalDate ngay, String chiTiet, MockMultipartFile anh) throws Exception {
        var req = multipart(urlThuoc());
        if (ngay != null) {
            req.param("ngayApDung", ngay.toString());
        }
        if (chiTiet != null) {
            req.param("chiTietThuoc", chiTiet);
        }
        if (anh != null) {
            req.file(anh);
        }
        ResultActions kq = goi(ai, req, null);
        String body = kq.andReturn().getResponse().getContentAsString();
        if (body.contains("/uploads/don-thuoc/")) {
            anhDaTao.add(JsonPath.read(body, "$.data.anhDonThuoc"));
        }
        return kq;
    }

    private Integer taoDonThuoc(LocalDate ngay) throws Exception {
        String body = danThuoc("ph01", ngay, "Siro ho 5ml sau ăn trưa", null).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.maDonThuoc");
    }

    private ResultActions choUong(String ai, Integer lop, Integer maDon) throws Exception {
        return goi(ai, patch("/api/giao-vien/lop/" + lop + "/don-thuoc/" + maDon + "/da-cho-uong"), null);
    }

    private int soThu(String tenDangNhap, String tieuDe) {
        entityManager.flush();
        return jdbc.queryForObject("""
                SELECT COUNT(*) FROM ThongBao tb JOIN TaiKhoan tk ON tk.MaTaiKhoan = tb.MaNguoiNhan
                WHERE tk.TenDangNhap = ? AND tb.TieuDe = ?""", Integer.class, tenDangNhap, tieuDe);
    }

    private void ghiDiemDanh(LocalDate ngay, String trangThai, boolean coAn, String gioDen) {
        jdbc.update("""
                INSERT INTO DiemDanh (MaTre, MaLop, NgayDiemDanh, TrangThai, GioDen, CoAnBanTru, NguoiCapNhat)
                VALUES (?, ?, ?, ?, ?, ?, ?)""", khang, lopLa1, ngay, trangThai, gioDen, coAn, gv01);
        entityManager.clear();
    }

    private static boolean laNgayHoc(LocalDate d) {
        return d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY;
    }

    private static LocalDate ngayHocTu(LocalDate d) {
        while (!laNgayHoc(d)) {
            d = d.plusDays(1);
        }
        return d;
    }

    // ================================================================== Đơn xin nghỉ

    @Test
    void xacNhanDonNghi_ghiVangCoPhepKhongAn_giuNgayCoMat() throws Exception {
        LocalDate tu = homNay;
        LocalDate den = homNay.plusDays(6); // luôn có 5 ngày học
        LocalDate ngayCoMat = ngayHocTu(tu);
        LocalDate ngayVang = ngayHocTu(ngayCoMat.plusDays(1));
        ghiDiemDanh(ngayCoMat, "Có mặt", true, "07:30");
        ghiDiemDanh(ngayVang, "Vắng không phép", false, null);
        int thuGvTruoc = soThu("gv01", "Đơn xin nghỉ: " + KHANG);

        Integer ma = taoDonNghi(tu, den);
        assertThat(soThu("gv01", "Đơn xin nghỉ: " + KHANG)).isEqualTo(thuGvTruoc + 1);

        goi("gv01", get("/api/giao-vien/lop/" + lopLa1 + "/don-nghi").param("trangThai", "Chờ duyệt"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.maDonNghi == " + ma + ")].soNgayHoc").value(contains(5)))
                .andExpect(jsonPath("$.data[?(@.maDonNghi == " + ma + ")].tenPhuHuynh").value(contains(notNullValue())));
        goi("gv01", get("/api/giao-vien/lop/" + lopLa1 + "/don-nghi/cho-duyet"), null)
                .andExpect(jsonPath("$.data.soLuong").value(greaterThanOrEqualTo(1)));

        xuLy("gv01", lopLa1, ma, "Đã xác nhận", "Chúc bé mau khỏe")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Đã xác nhận đơn nghỉ"))
                .andExpect(jsonPath("$.data.trangThaiDuyet").value("Đã xác nhận"));

        entityManager.flush();
        List<Map<String, Object>> dd = jdbc.queryForList("""
                SELECT NgayDiemDanh, TrangThai, GioDen, CoAnBanTru FROM DiemDanh
                WHERE MaTre = ? AND NgayDiemDanh BETWEEN ? AND ? ORDER BY NgayDiemDanh""", khang, tu, den);
        assertThat(dd).hasSize(5); // chỉ ngày học, không có thứ 7 / CN
        for (Map<String, Object> r : dd) {
            LocalDate ngay = ((java.sql.Date) r.get("NgayDiemDanh")).toLocalDate();
            assertThat(laNgayHoc(ngay)).isTrue();
            if (ngay.equals(ngayCoMat)) {
                assertThat(r.get("TrangThai")).isEqualTo("Có mặt");
                assertThat(r.get("CoAnBanTru")).isEqualTo(true);
            } else {
                assertThat(r.get("TrangThai")).isEqualTo("Vắng có phép");
                assertThat(r.get("CoAnBanTru")).isEqualTo(false);
                assertThat(r.get("GioDen")).isNull();
            }
        }
        assertThat(soThu("ph01", "Đơn nghỉ của " + KHANG + " đã được xác nhận")).isEqualTo(1);
        String noiDung = jdbc.queryForObject("""
                SELECT TOP 1 tb.NoiDung FROM ThongBao tb JOIN TaiKhoan tk ON tk.MaTaiKhoan = tb.MaNguoiNhan
                WHERE tk.TenDangNhap = 'ph01' AND tb.TieuDe = ?""", String.class,
                "Đơn nghỉ của " + KHANG + " đã được xác nhận");
        assertThat(noiDung).contains("4 ngày học", "không tính tiền ăn", "Cô nhắn: Chúc bé mau khỏe");

        // Đã xử lý => không xử lý lại, không hủy được
        xuLy("gv01", lopLa1, ma, "Từ chối", "").andExpect(status().isConflict());
        xuLy("gv01", lopLa1, ma, "Đã xác nhận", "").andExpect(status().isConflict());
        goi("ph01", delete(urlNghi() + "/" + ma), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Đơn đã được cô xử lý, không hủy được"));
    }

    @Test
    void tuChoiDonNghi_khongGhiDiemDanh() throws Exception {
        LocalDate ngay = ngayHocTu(homNay.plusDays(1));
        Integer ma = taoDonNghi(ngay, ngay);
        xuLy("gv01", lopLa1, ma, "Từ chối", "Lớp có hoạt động ngoại khóa")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Đã từ chối đơn nghỉ"))
                .andExpect(jsonPath("$.data.trangThaiDuyet").value("Từ chối"));
        entityManager.flush();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM DiemDanh WHERE MaTre = ? AND NgayDiemDanh = ?",
                Integer.class, khang, ngay)).isZero();
        assertThat(soThu("ph01", "Đơn nghỉ của " + KHANG + " chưa được chấp nhận")).isEqualTo(1);
        // Đơn bị từ chối không chặn đơn mới trùng ngày
        taoDonNghi(ngay, ngay);
        goi("ph01", get(urlNghi()), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[*].trangThaiDuyet").value(containsInAnyOrder("Chờ duyệt", "Từ chối")));
    }

    @Test
    void taoDonNghi_kiemTraNgay_trungDon() throws Exception {
        LocalDate thu7 = homNay.with(java.time.temporal.TemporalAdjusters.next(DayOfWeek.SATURDAY));
        xinNghi("ph01", homNay.plusDays(2), homNay.plusDays(1), "x").andExpect(status().isBadRequest());
        xinNghi("ph01", homNay.minusDays(8), homNay.minusDays(8), "x").andExpect(status().isBadRequest());
        xinNghi("ph01", homNay.plusDays(61), homNay.plusDays(61), "x").andExpect(status().isBadRequest());
        xinNghi("ph01", homNay, homNay.plusDays(30), "x").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(startsWith("Mỗi đơn nghỉ tối đa 30 ngày")));
        xinNghi("ph01", thu7, thu7.plusDays(1), "x").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("không có ngày học")));
        xinNghi("ph01", homNay, homNay, "  ").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.lyDo").exists());
        goi("ph01", post(urlNghi()), "{\"lyDo\":\"x\"}").andExpect(status().isBadRequest());

        LocalDate d = ngayHocTu(homNay.plusDays(1));
        taoDonNghi(d, d.plusDays(2));
        xinNghi("ph01", d.plusDays(1), d.plusDays(5), "trùng").andExpect(status().isConflict());
        xinNghi("ph01", d.minusDays(1), d, "trùng").andExpect(status().isConflict());
    }

    @Test
    void huyDonNghi_chiKhiChoDuyet() throws Exception {
        LocalDate d = ngayHocTu(homNay.plusDays(1));
        Integer ma = taoDonNghi(d, d);
        goi("ph02", delete(urlNghi() + "/" + ma), null).andExpect(status().isForbidden());
        goi("ph01", delete(urlNghi() + "/999999"), null).andExpect(status().isNotFound());
        goi("ph01", delete(urlNghi() + "/" + ma), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Đã hủy đơn xin nghỉ"));
        goi("ph01", get(urlNghi()), null).andExpect(jsonPath("$.data.length()").value(0));
        goi("ph01", delete(urlNghi() + "/" + ma), null).andExpect(status().isNotFound());
    }

    @Test
    void donNghi_chongIdor() throws Exception {
        LocalDate d = ngayHocTu(homNay.plusDays(1));
        Integer ma = taoDonNghi(d, d);
        goi("ph02", get(urlNghi()), null).andExpect(status().isForbidden());
        xinNghi("ph02", d, d, "x").andExpect(status().isForbidden());
        goi("gv02", get("/api/giao-vien/lop/" + lopLa1 + "/don-nghi"), null).andExpect(status().isForbidden());
        xuLy("gv02", lopLa1, ma, "Đã xác nhận", "").andExpect(status().isForbidden());
        // gv01 có dạy Chồi 1 nhưng đơn thuộc lớp Lá 1 => không thấy
        xuLy("gv01", lopChoi1, ma, "Đã xác nhận", "").andExpect(status().isNotFound());
        xuLy("gv01", lopLa1, ma, "Chờ duyệt", "").andExpect(status().isBadRequest());
        goi("ph01", get("/api/giao-vien/lop/" + lopLa1 + "/don-nghi"), null).andExpect(status().isForbidden());
    }

    // ================================================================== Đơn dặn thuốc

    @Test
    void danThuoc_choUong_thongBaoPhuHuynh() throws Exception {
        int thuGvTruoc = soThu("gv01", "Dặn thuốc: " + KHANG);
        danThuoc("ph01", homNay, "Siro ho 5ml sau ăn trưa", new MockMultipartFile("anh", "don.png", "image/png", PNG))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.anhDonThuoc").value(startsWith("/uploads/don-thuoc/")))
                .andExpect(jsonPath("$.data.trangThaiUong").value("Chưa uống"));
        assertThat(anhDaTao).hasSize(1);
        assertThat(Files.exists(Path.of("uploads", anhDaTao.getFirst().substring("/uploads/".length())))).isTrue();
        assertThat(soThu("gv01", "Dặn thuốc: " + KHANG)).isEqualTo(thuGvTruoc + 1);

        String ds = goi("gv01", get("/api/giao-vien/lop/" + lopLa1 + "/don-thuoc"), null)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<Integer> ma = JsonPath.read(ds, "$.data[?(@.hoTenTre == '" + KHANG + "')].maDonThuoc");
        assertThat(ma).hasSize(1);

        choUong("gv01", lopLa1, ma.getFirst()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiUong").value("Đã cho uống"))
                .andExpect(jsonPath("$.data.giaoVienXacNhan").value(notNullValue()))
                .andExpect(jsonPath("$.data.thoiGianChoUong").value(notNullValue()));
        assertThat(soThu("ph01", KHANG + " đã được cho uống thuốc")).isEqualTo(1);

        choUong("gv01", lopLa1, ma.getFirst()).andExpect(status().isConflict());
        goi("ph01", delete(urlThuoc() + "/" + ma.getFirst()), null).andExpect(status().isConflict());
        goi("ph01", get(urlThuoc()), null).andExpect(jsonPath("$.data[0].trangThaiUong").value("Đã cho uống"));
    }

    @Test
    void choUong_chiTrongNgay_vaTreCoMat() throws Exception {
        Integer mai = taoDonThuoc(homNay.plusDays(1));
        choUong("gv01", lopLa1, mai).andExpect(status().isBadRequest());
        goi("ph01", delete(urlThuoc() + "/" + mai), null).andExpect(status().isOk());

        ghiDiemDanh(homNay, "Vắng có phép", false, null);
        Integer homNayVang = taoDonThuoc(homNay);
        choUong("gv01", lopLa1, homNayVang).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("vắng hôm nay")));
    }

    @Test
    void danThuoc_kiemTraDuLieu_vaIdor() throws Exception {
        danThuoc("ph01", homNay.minusDays(1), "x", null).andExpect(status().isBadRequest());
        danThuoc("ph01", homNay.plusDays(15), "x", null).andExpect(status().isBadRequest());
        danThuoc("ph01", homNay, "   ", null).andExpect(status().isBadRequest());
        danThuoc("ph01", null, "x", null).andExpect(status().isBadRequest());
        danThuoc("ph01", homNay, "x".repeat(1001), null).andExpect(status().isBadRequest());
        danThuoc("ph01", homNay, "x", new MockMultipartFile("anh", "a.png", "image/png", "khong phai anh".getBytes()))
                .andExpect(status().isBadRequest());
        assertThat(anhDaTao).isEmpty();

        Integer ma = taoDonThuoc(homNay);
        danThuoc("ph02", homNay, "x", null).andExpect(status().isForbidden());
        goi("ph02", get(urlThuoc()), null).andExpect(status().isForbidden());
        goi("ph02", delete(urlThuoc() + "/" + ma), null).andExpect(status().isForbidden());
        goi("gv02", get("/api/giao-vien/lop/" + lopLa1 + "/don-thuoc"), null).andExpect(status().isForbidden());
        choUong("gv02", lopLa1, ma).andExpect(status().isForbidden());
        choUong("gv01", lopChoi1, ma).andExpect(status().isNotFound());
        goi("ph01", delete(urlThuoc() + "/999999"), null).andExpect(status().isNotFound());
    }
}
