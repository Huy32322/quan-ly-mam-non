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

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Ngày 12: tin trang chủ + thông báo theo phạm vi. Mọi dòng rollback sau mỗi test. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminThongBaoControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManager entityManager;

    private final Map<String, String> token = new HashMap<>();
    private Integer lop;

    @BeforeEach
    void chuanBi() {
        lop = jdbc.queryForObject("SELECT MaLopHienTai FROM TreEm WHERE HoTen = N'Nguyễn Minh Khang'", Integer.class);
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
        if (ai != null) {
            req.header("Authorization", "Bearer " + tk(ai));
        }
        if (json != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(req);
    }

    @Test
    void tinTrangChu_dangSuaXoa_vaChiThaoTacTrenTinCongKhai() throws Exception {
        String body = goi("admin", post("/api/admin/tin-tuc"), """
                {"tieuDe":"  Ngày hội 2099  ","noiDung":"Mời phụ huynh tham dự"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tieuDe").value("Ngày hội 2099"))
                .andReturn().getResponse().getContentAsString();
        Integer ma = JsonPath.read(body, "$.data.maThongBao");

        goi(null, get("/api/public/tin-tuc/" + ma), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.noiDung").value("Mời phụ huynh tham dự"));
        goi(null, get("/api/public/tin-tuc?soLuong=50"), null)
                .andExpect(jsonPath("$.data[*].maThongBao", hasItem(ma)));
        goi("admin", get("/api/admin/tin-tuc?kichThuoc=5"), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].maThongBao").value(ma));

        goi("admin", put("/api/admin/tin-tuc/" + ma), "{\"tieuDe\":\"Ngày hội 2099 (dời)\",\"noiDung\":\"Dời sang thứ Bảy\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.tieuDe").value("Ngày hội 2099 (dời)"));
        goi("admin", put("/api/admin/tin-tuc/" + ma), "{\"tieuDe\":\"\",\"noiDung\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tieuDe").exists()).andExpect(jsonPath("$.errors.noiDung").exists());

        // Thông báo riêng tư (có người nhận) không được lộ qua API tin công khai, không sửa / xóa được ở đây
        String noiBo = goi("admin", post("/api/admin/thong-bao"), """
                {"tieuDe":"Riêng 2099","noiDung":"x","phamVi":"LOP","maLop":%d,"doiTuong":"PHU_HUYNH"}""".formatted(lop))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat((Integer) JsonPath.read(noiBo, "$.data.soNguoiNhan")).isPositive();
        entityManager.flush();
        Integer maRieng = jdbc.queryForObject("SELECT TOP 1 MaThongBao FROM ThongBao WHERE TieuDe = N'Riêng 2099'", Integer.class);
        goi(null, get("/api/public/tin-tuc/" + maRieng), null).andExpect(status().isNotFound());
        goi("admin", delete("/api/admin/tin-tuc/" + maRieng), null).andExpect(status().isNotFound());

        goi("gv01", post("/api/admin/tin-tuc"), "{\"tieuDe\":\"x\",\"noiDung\":\"y\"}").andExpect(status().isForbidden());
        goi("admin", delete("/api/admin/tin-tuc/" + ma), null).andExpect(status().isOk());
        goi(null, get("/api/public/tin-tuc/" + ma), null).andExpect(status().isNotFound());
    }

    @Test
    void guiThongBaoTheoLop_choPhuHuynhVaGiaoVien_thongKeDaDoc() throws Exception {
        int soPh = jdbc.queryForObject("""
                SELECT COUNT(DISTINCT p.MaTaiKhoan) FROM TreEm t JOIN PhuHuynh p ON p.MaPhuHuynh = t.MaPhuHuynh
                WHERE t.MaLopHienTai = ? AND t.TrangThaiHoc = N'Đang học'""", Integer.class, lop);
        int soGv = jdbc.queryForObject("""
                SELECT COUNT(DISTINCT g.MaTaiKhoan) FROM PhanCongGiangDay pc JOIN GiaoVien g ON g.MaGiaoVien = pc.MaGiaoVien
                WHERE pc.MaLop = ?""", Integer.class, lop);
        assertThat(soPh).isPositive();
        assertThat(soGv).isPositive();

        String url = "/api/admin/thong-bao/so-nguoi-nhan?phamVi=LOP&maLop=" + lop + "&doiTuong=";
        goi("admin", get(url + "PHU_HUYNH"), null).andExpect(jsonPath("$.data.soNguoiNhan").value(soPh));
        goi("admin", get(url + "GIAO_VIEN"), null).andExpect(jsonPath("$.data.soNguoiNhan").value(soGv));
        goi("admin", get(url + "TAT_CA"), null).andExpect(jsonPath("$.data.soNguoiNhan").value(soPh + soGv));

        goi("admin", post("/api/admin/thong-bao"), """
                {"tieuDe":"Họp phụ huynh 2099","noiDung":"17h thứ Sáu","phamVi":"LOP","maLop":%d,"doiTuong":"TAT_CA"}"""
                .formatted(lop))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Đã gửi thông báo tới " + (soPh + soGv) + " người"));
        entityManager.flush();

        // Phụ huynh ph01 (con học lớp này) nhận được, đánh dấu đã đọc
        Integer maTb = jdbc.queryForObject("""
                SELECT t.MaThongBao FROM ThongBao t JOIN TaiKhoan k ON k.MaTaiKhoan = t.MaNguoiNhan
                WHERE t.TieuDe = N'Họp phụ huynh 2099' AND k.TenDangNhap = 'ph01'""", Integer.class);
        goi("ph01", patch("/api/thong-bao/" + maTb + "/da-doc"), null).andExpect(status().isOk());
        entityManager.clear();

        goi("admin", get("/api/admin/thong-bao/dot-gui?loai=NoiBo&kichThuoc=5"), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].tieuDe").value("Họp phụ huynh 2099"))
                .andExpect(jsonPath("$.data.items[0].soNguoiNhan").value(soPh + soGv))
                .andExpect(jsonPath("$.data.items[0].soPhuHuynh").value(soPh))
                .andExpect(jsonPath("$.data.items[0].soGiaoVien").value(soGv))
                .andExpect(jsonPath("$.data.items[0].soDaDoc").value(1))
                .andExpect(jsonPath("$.data.items[0].tenLop").isNotEmpty())
                .andExpect(jsonPath("$.data.items[0].soTieuDe").value(1));
    }

    @Test
    void guiThongBao_kiemTraDuLieu_vaGiaoVienToanTruong() throws Exception {
        goi("admin", post("/api/admin/thong-bao"), """
                {"tieuDe":"x","noiDung":"y","phamVi":"LOP","doiTuong":"PHU_HUYNH"}""")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.maLop").value("Vui lòng chọn lớp"));
        goi("admin", post("/api/admin/thong-bao"), """
                {"tieuDe":"","noiDung":"y","phamVi":"CA_NHAN","doiTuong":"AI_DO"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tieuDe").exists())
                .andExpect(jsonPath("$.errors.phamVi").exists())
                .andExpect(jsonPath("$.errors.doiTuong").exists());
        goi("admin", get("/api/admin/thong-bao/so-nguoi-nhan?phamVi=LOP&maLop=999999&doiTuong=TAT_CA"), null)
                .andExpect(status().isNotFound());

        int soGv = jdbc.queryForObject("""
                SELECT COUNT(*) FROM TaiKhoan k JOIN VaiTro v ON v.MaVaiTro = k.MaVaiTro
                WHERE v.TenVaiTro = N'GiaoVien' AND k.TrangThai = 1""", Integer.class);
        goi("admin", get("/api/admin/thong-bao/so-nguoi-nhan?phamVi=TOAN_TRUONG&doiTuong=GIAO_VIEN"), null)
                .andExpect(jsonPath("$.data.soNguoiNhan").value(soGv));
        goi("admin", get("/api/admin/thong-bao/dot-gui?loai=ChungTruong"), null).andExpect(status().isBadRequest());
        goi("gv01", get("/api/admin/thong-bao/dot-gui"), null).andExpect(status().isForbidden());
    }
}
