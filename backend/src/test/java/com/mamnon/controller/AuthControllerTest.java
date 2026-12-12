package com.mamnon.controller;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Kiểm thử ngày 2: đăng nhập JWT, refresh token xoay vòng, phân quyền theo vai trò.
 * Chạy trên CSDL demo thật; @Transactional => mọi thay đổi (RefreshToken, TrangThai) được rollback.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthControllerTest {

    private static final String MAT_KHAU = "123456";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManager entityManager;

    private MvcResult dangNhap(String dinhDanh, String matKhau) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dinhDanh\":\"" + dinhDanh + "\",\"matKhau\":\"" + matKhau + "\"}"))
                .andReturn();
    }

    private String accessToken(MvcResult r) throws Exception {
        return JsonPath.read(r.getResponse().getContentAsString(), "$.data.accessToken");
    }

    private String token(String tenDangNhap) throws Exception {
        return accessToken(dangNhap(tenDangNhap, MAT_KHAU));
    }

    // ------------------------------------------------------------ Đăng nhập

    @Test
    void dangNhapBangTenDangNhap_TraAccessTokenVaCookieHttpOnly() throws Exception {
        MvcResult r = dangNhap("admin", MAT_KHAU);

        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        assertThat(accessToken(r)).isNotBlank();
        assertThat((String) JsonPath.read(r.getResponse().getContentAsString(), "$.data.nguoiDung.vaiTro")).isEqualTo("Admin");
        Cookie c = r.getResponse().getCookie("refresh_token");
        assertThat(c).isNotNull();
        assertThat(c.isHttpOnly()).isTrue();
        assertThat(c.getPath()).isEqualTo("/api/auth");
        // Refresh token không được lộ trong body
        assertThat(r.getResponse().getContentAsString()).doesNotContain(c.getValue());
        // CSDL chỉ lưu bản băm, không lưu token gốc (flush vì transaction của test chưa commit)
        entityManager.flush();
        String daLuu = jdbc.queryForObject("SELECT RefreshToken FROM TaiKhoan WHERE TenDangNhap='admin'", String.class);
        assertThat(daLuu).hasSize(64).isNotEqualTo(c.getValue());
    }

    /** Dòng Set-Cookie của 1 cookie (cookie phiên = không có Max-Age). */
    private static String setCookie(MvcResult r, String ten) {
        return r.getResponse().getHeaders("Set-Cookie").stream()
                .filter(h -> h.startsWith(ten + "="))
                .findFirst().orElse(null);
    }

    @Test
    void khongGhiNho_CookiePhienVaGiuNguyenKhiLamMoi() throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dinhDanh\":\"admin\",\"matKhau\":\"123456\",\"ghiNho\":false}"))
                .andExpect(status().isOk()).andReturn();

        String refresh = setCookie(r, "refresh_token");
        String dau = setCookie(r, "phien_tam");
        assertThat(refresh).contains("HttpOnly").contains("Path=/api/auth").doesNotContain("Max-Age");
        assertThat(dau).startsWith("phien_tam=1").contains("HttpOnly").doesNotContain("Max-Age");

        // Làm mới phiên: refresh_token mới vẫn là cookie phiên (không tự biến thành 7 ngày)
        MvcResult moi = mvc.perform(post("/api/auth/refresh")
                        .cookie(r.getResponse().getCookie("refresh_token"), new Cookie("phien_tam", "1")))
                .andExpect(status().isOk()).andReturn();
        assertThat(setCookie(moi, "refresh_token")).doesNotContain("Max-Age");
    }

    @Test
    void coGhiNhoHoacKhongGui_Cookie7NgayVaXoaDauPhienTam() throws Exception {
        MvcResult macDinh = dangNhap("admin", MAT_KHAU); // client cũ không gửi ghiNho
        assertThat(setCookie(macDinh, "refresh_token")).contains("Max-Age=604800");

        MvcResult coGhiNho = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dinhDanh\":\"admin\",\"matKhau\":\"123456\",\"ghiNho\":true}"))
                .andExpect(status().isOk()).andReturn();
        assertThat(setCookie(coGhiNho, "refresh_token")).contains("Max-Age=604800");
        assertThat(setCookie(coGhiNho, "phien_tam")).contains("Max-Age=0");

        // Làm mới không có dấu phiên tạm => vẫn 7 ngày
        MvcResult moi = mvc.perform(post("/api/auth/refresh").cookie(coGhiNho.getResponse().getCookie("refresh_token")))
                .andExpect(status().isOk()).andReturn();
        assertThat(setCookie(moi, "refresh_token")).contains("Max-Age=604800");
    }

    @Test
    void dangNhapBangSoDienThoai_TraDungVaiTroVaHoSo() throws Exception {
        MvcResult r = dangNhap("0912000001", MAT_KHAU);

        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        String body = r.getResponse().getContentAsString();
        assertThat((String) JsonPath.read(body, "$.data.nguoiDung.vaiTro")).isEqualTo("PhuHuynh");
        assertThat((String) JsonPath.read(body, "$.data.nguoiDung.tenDangNhap")).isEqualTo("ph01");
        assertThat((Integer) JsonPath.read(body, "$.data.nguoiDung.maPhuHuynh")).isNotNull();
    }

    @Test
    void saiMatKhauVaTaiKhoanKhongTonTai_CungThongBao401() throws Exception {
        MvcResult saiMk = dangNhap("admin", "sai-mat-khau");
        MvcResult khongCo = dangNhap("khong_ton_tai", MAT_KHAU);

        assertThat(saiMk.getResponse().getStatus()).isEqualTo(401);
        assertThat(khongCo.getResponse().getStatus()).isEqualTo(401);
        // Cùng 1 thông báo => không dò được tài khoản nào tồn tại
        assertThat((String) JsonPath.read(saiMk.getResponse().getContentAsString(), "$.message"))
                .isEqualTo(JsonPath.read(khongCo.getResponse().getContentAsString(), "$.message"));
    }

    @Test
    void taiKhoanBiKhoa_403() throws Exception {
        jdbc.update("UPDATE TaiKhoan SET TrangThai = 0 WHERE TenDangNhap = 'ph26'");

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dinhDanh\":\"ph26\",\"matKhau\":\"123456\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("khóa")));
    }

    @Test
    void thieuTruong_400KemLoiTungTruong() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"dinhDanh\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dinhDanh").exists())
                .andExpect(jsonPath("$.errors.matKhau").exists());
    }

    // ------------------------------------------------------------ Token & phân quyền

    @Test
    void me_KhongCoToken401_CoToken200() throws Exception {
        mvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token("gv01")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.vaiTro").value("GiaoVien"))
                .andExpect(jsonPath("$.data.maGiaoVien").isNumber());
    }

    @Test
    void phanQuyenTheoVaiTro() throws Exception {
        String phuHuynh = token("ph01");
        String giaoVien = token("gv01");
        String admin = token("admin");

        mvc.perform(get("/api/admin/bat-ky").header("Authorization", "Bearer " + phuHuynh))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/phu-huynh/bat-ky").header("Authorization", "Bearer " + giaoVien))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/giao-vien/bat-ky").header("Authorization", "Bearer " + admin))
                .andExpect(status().isForbidden());
        // Đúng vai trò thì qua được tầng bảo mật (404 vì chưa có API thật)
        mvc.perform(get("/api/admin/bat-ky").header("Authorization", "Bearer " + admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void tokenGiaMao_401_NhungKhongChanTrangCongKhai() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/public/khoi-lop").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isOk());
    }

    // ------------------------------------------------------------ Refresh token

    /**
     * Chạy NGOÀI transaction của test (mỗi request tự commit/rollback như chạy thật), vì việc thu hồi phiên
     * xảy ra ngay trước khi ném lỗi: test trong transaction sẽ không phát hiện được nếu lệnh thu hồi bị rollback.
     */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void refresh_XoayVongToken_DungLaiTokenCuBiThuHoi() throws Exception {
        try {
            Cookie cu = dangNhap("ph02", MAT_KHAU).getResponse().getCookie("refresh_token");

            MvcResult lan1 = mvc.perform(post("/api/auth/refresh").cookie(cu)).andReturn();
            assertThat(lan1.getResponse().getStatus()).isEqualTo(200);
            assertThat(accessToken(lan1)).isNotBlank();
            Cookie moi = lan1.getResponse().getCookie("refresh_token");
            assertThat(moi.getValue()).isNotEqualTo(cu.getValue());

            // Dùng lại token cũ (giả lập bị đánh cắp) => 401 và thu hồi luôn phiên đang hoạt động
            mvc.perform(post("/api/auth/refresh").cookie(cu)).andExpect(status().isUnauthorized());
            String trongCsdl = jdbc.queryForObject("SELECT RefreshToken FROM TaiKhoan WHERE TenDangNhap='ph02'", String.class);
            assertThat(trongCsdl).as("phiên phải bị thu hồi thật trong CSDL").isNull();
            mvc.perform(post("/api/auth/refresh").cookie(moi)).andExpect(status().isUnauthorized());
        } finally {
            jdbc.update("UPDATE TaiKhoan SET RefreshToken = NULL WHERE TenDangNhap = 'ph02'");
        }
    }

    @Test
    void refreshTokenKhongDungThayAccessToken() throws Exception {
        Cookie refresh = dangNhap("ph03", MAT_KHAU).getResponse().getCookie("refresh_token");

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + refresh.getValue()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshKhongCoCookie_401() throws Exception {
        mvc.perform(post("/api/auth/refresh")).andExpect(status().isUnauthorized());
    }

    @Test
    void dangXuat_XoaCookieVaVoHieuRefreshToken() throws Exception {
        Cookie refresh = dangNhap("ph04", MAT_KHAU).getResponse().getCookie("refresh_token");

        MvcResult r = mvc.perform(post("/api/auth/logout").cookie(refresh)).andExpect(status().isOk()).andReturn();
        assertThat(r.getResponse().getCookie("refresh_token").getMaxAge()).isZero();
        assertThat(setCookie(r, "phien_tam")).contains("Max-Age=0"); // dấu "không ghi nhớ" cũng bị xóa

        mvc.perform(post("/api/auth/refresh").cookie(refresh)).andExpect(status().isUnauthorized());
    }
}
