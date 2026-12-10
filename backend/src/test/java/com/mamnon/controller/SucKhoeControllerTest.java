package com.mamnon.controller;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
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

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Ngày 9: sức khỏe định kỳ. Dữ liệu mẫu có 3 đợt đo 14/09, 12/10, 16/11/2026 cho mọi trẻ.
 * Bé Khang (Lá 1, gv01 chủ nhiệm, con ph01). Dòng CSDL rollback.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SucKhoeControllerTest {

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
    private LocalDate homNay;
    private Integer lopLa1;
    private Integer khang;
    private Integer treMam1;

    @BeforeEach
    void chuanBi() {
        homNay = LocalDate.now(clock);
        lopLa1 = jdbc.queryForObject("""
                SELECT l.MaLop FROM LopHoc l JOIN NamHoc n ON n.MaNamHoc = l.MaNamHoc
                WHERE l.TenLop = N'Lá 1' AND n.DangHienHanh = 1""", Integer.class);
        khang = jdbc.queryForObject("SELECT MaTre FROM TreEm WHERE HoTen = N'" + KHANG + "'", Integer.class);
        treMam1 = jdbc.queryForObject("SELECT MaTre FROM TreEm WHERE HoTen = N'Phạm Đức Huy'", Integer.class);
        jdbc.update("DELETE FROM DiemDanh WHERE MaTre = ? AND NgayDiemDanh = ?", khang, homNay);
        jdbc.update("DELETE FROM SucKhoeDinhKy WHERE MaTre = ? AND NgayDo >= ?", khang, homNay.minusDays(7));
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

    private String url() {
        return "/api/giao-vien/lop/" + lopLa1 + "/suc-khoe";
    }

    private ResultActions luu(LocalDate ngay, Integer maTre, String cao, String nang, String danhGia) throws Exception {
        return goi("gv01", put(url()), """
                {"ngay":"%s","ds":[{"maTre":%d,"chieuCaoCm":%s,"canNangKg":%s,"danhGiaTheChat":%s}]}"""
                .formatted(ngay, maTre, cao, nang, danhGia == null ? "null" : "\"" + danhGia + "\""));
    }

    private int soThu(String tieuDe) {
        entityManager.flush();
        return jdbc.queryForObject("""
                SELECT COUNT(*) FROM ThongBao tb JOIN TaiKhoan tk ON tk.MaTaiKhoan = tb.MaNguoiNhan
                WHERE tk.TenDangNhap = 'ph01' AND tb.TieuDe = ?""", Integer.class, tieuDe);
    }

    private String dongKhang() {
        return "$.data.ds[?(@.maTre == " + khang + ")]";
    }

    @Test
    void nhapSoDo_tinhBmi_baoPhuHuynhLanDau() throws Exception {
        goi("gv01", get(url()), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.duocSua").value(true))
                .andExpect(jsonPath(dongKhang() + ".lanTruoc.ngayDo").value(contains("2026-11-16")))
                .andExpect(jsonPath(dongKhang() + ".soDo").value(contains(nullValue())));

        luu(homNay, khang, "114.2", "19.5", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Đã lưu số đo 1 trẻ"))
                .andExpect(jsonPath(dongKhang() + ".soDo.chiSoBMI").value(contains(14.95)))
                .andExpect(jsonPath(dongKhang() + ".soDo.danhGiaTheChat").value(contains("Bình thường")))
                .andExpect(jsonPath("$.data.daDo").value(1));
        String tieuDe = "Kết quả đo sức khỏe của " + KHANG;
        assertThat(soThu(tieuDe)).isEqualTo(1);
        String noiDung = jdbc.queryForObject("""
                SELECT TOP 1 tb.NoiDung FROM ThongBao tb JOIN TaiKhoan tk ON tk.MaTaiKhoan = tb.MaNguoiNhan
                WHERE tk.TenDangNhap = 'ph01' AND tb.TieuDe = ?""", String.class, tieuDe);
        assertThat(noiDung).contains("cao 114,2 cm", "nặng 19,5 kg", "BMI 14,95", "(Bình thường)");

        // Sửa số đo trong ngày: cập nhật, không báo lại; đánh giá do cô ghi được giữ
        luu(homNay, khang, "114.5", "19.8", "Bé khỏe, cần vận động thêm").andExpect(status().isOk())
                .andExpect(jsonPath(dongKhang() + ".soDo.chieuCaoCm").value(contains(114.5)))
                .andExpect(jsonPath(dongKhang() + ".soDo.danhGiaTheChat").value(contains("Bé khỏe, cần vận động thêm")));
        assertThat(soThu(tieuDe)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM SucKhoeDinhKy WHERE MaTre = ? AND NgayDo = ?",
                Integer.class, khang, homNay)).isEqualTo(1);

        // Phụ huynh xem tăng trưởng: cũ trước, có tháng tuổi
        goi("ph01", get("/api/phu-huynh/con/" + khang + "/suc-khoe"), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hoTen").value(KHANG))
                .andExpect(jsonPath("$.data.ds.length()").value(4))
                .andExpect(jsonPath("$.data.ds[0].ngayDo").value("2026-09-14"))
                .andExpect(jsonPath("$.data.ds[0].tuoiThang").value(67))
                .andExpect(jsonPath("$.data.ds[3].ngayDo").value(homNay.toString()));

        // Xóa số đo nhập nhầm
        goi("gv01", delete(url() + "/" + khang).param("ngay", homNay.toString()), null).andExpect(status().isOk())
                .andExpect(jsonPath(dongKhang() + ".soDo").value(contains(nullValue())));
        goi("gv01", delete(url() + "/" + khang).param("ngay", homNay.toString()), null).andExpect(status().isNotFound());
    }

    @Test
    void kiemTraDuLieu() throws Exception {
        luu(homNay, khang, "109.0", "19.0", null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("thấp hơn lần đo ngày 16/11/2026")));
        luu(homNay, khang, "200", "19", null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['ds[0].chieuCaoCm']").value("Chiều cao tối đa 150 cm"));
        luu(homNay, khang, "114.25", "19", null).andExpect(status().isBadRequest());
        luu(homNay, khang, "114", "19.555", null).andExpect(status().isBadRequest());
        luu(homNay, khang, "114", "null", null).andExpect(status().isBadRequest());
        luu(homNay.plusDays(1), khang, "114", "19", null).andExpect(status().isBadRequest());
        luu(homNay.minusDays(8), khang, "114", "19", null).andExpect(status().isBadRequest());
        luu(homNay, treMam1, "100", "16", null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("không đang học lớp")));
        goi("gv01", put(url()), """
                {"ngay":"%s","ds":[{"maTre":%d,"chieuCaoCm":114,"canNangKg":19},{"maTre":%d,"chieuCaoCm":114,"canNangKg":19}]}"""
                .formatted(homNay, khang, khang)).andExpect(status().isBadRequest());

        Integer gv = jdbc.queryForObject("""
                SELECT g.MaGiaoVien FROM GiaoVien g JOIN TaiKhoan t ON t.MaTaiKhoan = g.MaTaiKhoan
                WHERE t.TenDangNhap = 'gv01'""", Integer.class);
        jdbc.update("""
                INSERT INTO DiemDanh (MaTre, MaLop, NgayDiemDanh, TrangThai, CoAnBanTru, NguoiCapNhat)
                VALUES (?, ?, ?, N'Vắng có phép', 0, ?)""", khang, lopLa1, homNay, gv);
        luu(homNay, khang, "114", "19", null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("vắng ngày")));
    }

    @Test
    void chongIdor() throws Exception {
        goi("gv02", get(url()), null).andExpect(status().isForbidden());
        goi("gv02", put(url()), """
                {"ngay":"%s","ds":[{"maTre":%d,"chieuCaoCm":114,"canNangKg":19}]}""".formatted(homNay, khang))
                .andExpect(status().isForbidden());
        goi("ph02", get("/api/phu-huynh/con/" + khang + "/suc-khoe"), null).andExpect(status().isForbidden());
        goi("ph01", get(url()), null).andExpect(status().isForbidden());
        goi("gv01", get("/api/phu-huynh/con/" + khang + "/suc-khoe"), null).andExpect(status().isForbidden());
    }
}
