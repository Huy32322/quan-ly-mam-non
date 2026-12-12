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
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Ngày 3: admin quản lý tài khoản giáo viên / phụ huynh (tạo, sửa, tìm kiếm, khóa, đặt lại mật khẩu).
 * @Transactional => mọi thay đổi trên CSDL demo được rollback sau mỗi test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminNhanSuControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManager entityManager;

    private String admin;

    @BeforeEach
    void dangNhapAdmin() throws Exception {
        admin = token("admin", "123456");
    }

    private MvcResult dangNhap(String dinhDanh, String matKhau) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"dinhDanh\":\"" + dinhDanh + "\",\"matKhau\":\"" + matKhau + "\"}")).andReturn();
    }

    private String token(String dinhDanh, String matKhau) throws Exception {
        return JsonPath.read(dangNhap(dinhDanh, matKhau).getResponse().getContentAsString(), "$.data.accessToken");
    }

    private ResultActions goi(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req, String json)
            throws Exception {
        req.header("Authorization", "Bearer " + admin);
        if (json != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(req);
    }

    private static String giaoVienJson(String tenDangNhap, String sdt) {
        return """
                {"tenDangNhap":"%s","hoTen":"Lê Thị Kiểm Thử","ngaySinh":"1995-03-15","gioiTinh":"Nữ",
                 "chuyenMon":"Mầm non","ngayVaoLam":"2024-08-01","email":"","soDienThoai":"%s"}"""
                .formatted(tenDangNhap, sdt);
    }

    private static String phuHuynhJson(String tenDangNhap, String sdt) {
        return """
                {"tenDangNhap":"%s","matKhau":"matkhau123","hoTen":"Phạm Văn Thử","quanHeVoiTre":"Bố",
                 "diaChi":"1 Đường Test, TP.HCM","soDienThoai":"%s"}""".formatted(tenDangNhap, sdt);
    }

    private Integer maTaiKhoan(String tenDangNhap) {
        entityManager.flush();
        return jdbc.queryForObject("SELECT MaTaiKhoan FROM TaiKhoan WHERE TenDangNhap = ?", Integer.class, tenDangNhap);
    }

    // ------------------------------------------------------------ Tạo tài khoản

    @Test
    void taoGiaoVien_KhongNhapMatKhau_SinhMatKhauTam_DangNhapDuocNgay() throws Exception {
        MvcResult r = goi(post("/api/admin/giao-vien"), giaoVienJson("gvtest99", "0987999001"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.hoSo.hoTen").value("Lê Thị Kiểm Thử"))
                .andExpect(jsonPath("$.data.hoSo.hoatDong").value(true))
                .andExpect(jsonPath("$.data.hoSo.email").value(nullValue()))
                .andExpect(jsonPath("$.data.matKhauTam", hasLength(10)))
                .andReturn();
        String matKhauTam = JsonPath.read(r.getResponse().getContentAsString(), "$.data.matKhauTam");
        // Không bao giờ trả hash / refresh token
        assertThat(r.getResponse().getContentAsString()).doesNotContain("matKhauHash", "refreshToken");

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dinhDanh\":\"0987999001\",\"matKhau\":\"" + matKhauTam + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nguoiDung.vaiTro").value("GiaoVien"))
                .andExpect(jsonPath("$.data.nguoiDung.maGiaoVien").isNumber());
    }

    @Test
    void taoPhuHuynh_TuDatMatKhau_KhongTraMatKhauTam() throws Exception {
        goi(post("/api/admin/phu-huynh"), phuHuynhJson("phtest99", "0912999001"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.matKhauTam").value(nullValue()))
                .andExpect(jsonPath("$.data.hoSo.soCon").value(0));
        assertThat(dangNhap("phtest99", "matkhau123").getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void taoTaiKhoan_TrungSoDienThoai_409CoThongBaoRo() throws Exception {
        goi(post("/api/admin/giao-vien"), giaoVienJson("gvtest99", "0912000001"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Số điện thoại 0912000001")));
    }

    @Test
    void taoTaiKhoan_TrungTenDangNhapKhacHoaThuong_409() throws Exception {
        goi(post("/api/admin/phu-huynh"), phuHuynhJson("PH01", "0912999002"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Tên đăng nhập")));
    }

    @Test
    void taoTaiKhoan_TenDangNhapToanChuSo_400() throws Exception {
        // Tên toàn số có thể trùng SĐT người khác => đăng nhập mơ hồ, nên bị chặn
        goi(post("/api/admin/phu-huynh"), phuHuynhJson("0912999003", "0912999003"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tenDangNhap", containsString("bắt đầu bằng chữ cái")));
    }

    @Test
    void taoTaiKhoan_ThieuTruongBatBuoc_400TheoTungTruong() throws Exception {
        goi(post("/api/admin/giao-vien"), "{\"tenDangNhap\":\"gvtest98\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.hoTen").value("Vui lòng nhập họ tên"))
                .andExpect(jsonPath("$.errors.soDienThoai").exists())
                .andExpect(jsonPath("$.errors.ngaySinh").exists());
    }

    // ------------------------------------------------------------ Danh sách / sửa

    @Test
    void danhSachGiaoVien_TimTheoTenDangNhap_CoLopPhuTrachNamHienHanh() throws Exception {
        goi(get("/api/admin/giao-vien").param("tuKhoa", "gv01"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tongSo").value(1))
                .andExpect(jsonPath("$.data.items[0].tenDangNhap").value("gv01"))
                .andExpect(jsonPath("$.data.items[0].lopPhuTrach", contains("Lá 1 (chủ nhiệm)", "Chồi 1 (dạy phụ)")));
    }

    @Test
    void danhSachPhuHuynh_TimTheoSdt_DemSoCon() throws Exception {
        goi(get("/api/admin/phu-huynh").param("tuKhoa", "0912000001"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].hoTen").value("Nguyễn Văn Hùng"))
                .andExpect(jsonPath("$.data.items[0].soCon").value(2));
    }

    @Test
    void danhSachPhuHuynh_PhanTrang() throws Exception {
        goi(get("/api/admin/phu-huynh").param("kichThuoc", "10").param("trang", "1"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(10)))
                .andExpect(jsonPath("$.data.trang").value(1))
                .andExpect(jsonPath("$.data.tongSo", greaterThanOrEqualTo(26)));
        goi(get("/api/admin/phu-huynh").param("kichThuoc", "1000"), null)
                .andExpect(status().isBadRequest());
    }

    @Test
    void suaPhuHuynh_DoiSdtTrungNguoiKhac_409_DoiSdtMoi_DangNhapBangSdtMoi() throws Exception {
        Integer maPh = jdbc.queryForObject("""
                SELECT p.MaPhuHuynh FROM PhuHuynh p JOIN TaiKhoan t ON t.MaTaiKhoan = p.MaTaiKhoan
                WHERE t.TenDangNhap = 'ph05'""", Integer.class);
        goi(put("/api/admin/phu-huynh/" + maPh), phuHuynhJson("boqua", "0912000001"))
                .andExpect(status().isConflict());
        goi(put("/api/admin/phu-huynh/" + maPh), phuHuynhJson("boqua", "0912999009"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soDienThoai").value("0912999009"))
                .andExpect(jsonPath("$.data.tenDangNhap").value("ph05")); // tên đăng nhập không đổi khi sửa
        assertThat(dangNhap("0912999009", "123456").getResponse().getStatus()).isEqualTo(200);
    }

    // ------------------------------------------------------------ Khóa / đặt lại mật khẩu

    @Test
    void khoaTaiKhoan_XoaRefreshToken_DangNhapBiChan_MoKhoaThiDangNhapLaiDuoc() throws Exception {
        dangNhap("ph02", "123456"); // tạo phiên => có refresh token trong CSDL
        Integer ma = maTaiKhoan("ph02");

        goi(patch("/api/admin/tai-khoan/" + ma + "/trang-thai"), "{\"hoatDong\":false}")
                .andExpect(status().isOk());
        entityManager.flush();
        assertThat(jdbc.queryForObject("SELECT RefreshToken FROM TaiKhoan WHERE MaTaiKhoan = ?", String.class, ma)).isNull();
        MvcResult biChan = dangNhap("ph02", "123456");
        assertThat(biChan.getResponse().getStatus()).isEqualTo(403);
        assertThat(biChan.getResponse().getContentAsString()).contains("bị khóa");

        goi(patch("/api/admin/tai-khoan/" + ma + "/trang-thai"), "{\"hoatDong\":true}")
                .andExpect(status().isOk());
        assertThat(dangNhap("ph02", "123456").getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void datLaiMatKhau_MatKhauCuHetDung_MatKhauTamDungDuoc() throws Exception {
        Integer ma = maTaiKhoan("gv03");
        MvcResult r = goi(post("/api/admin/tai-khoan/" + ma + "/dat-lai-mat-khau"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tenDangNhap").value("gv03"))
                .andReturn();
        String moi = JsonPath.read(r.getResponse().getContentAsString(), "$.data.matKhauTam");

        assertThat(dangNhap("gv03", "123456").getResponse().getStatus()).isEqualTo(401);
        assertThat(dangNhap("gv03", moi).getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void adminKhongTuKhoaHoacTuDatLaiMatKhauChoChinhMinh() throws Exception {
        Integer ma = maTaiKhoan("admin");
        goi(patch("/api/admin/tai-khoan/" + ma + "/trang-thai"), "{\"hoatDong\":false}")
                .andExpect(status().isBadRequest());
        goi(post("/api/admin/tai-khoan/" + ma + "/dat-lai-mat-khau"), null)
                .andExpect(status().isBadRequest());
    }

    @Test
    void taiKhoanKhongTonTai_404() throws Exception {
        goi(patch("/api/admin/tai-khoan/999999/trang-thai"), "{\"hoatDong\":false}")
                .andExpect(status().isNotFound());
        goi(put("/api/admin/giao-vien/999999"), giaoVienJson("gvtest97", "0987999002"))
                .andExpect(status().isNotFound());
    }

    @Test
    void giaoVienVaPhuHuynhKhongGoiDuocApiAdmin() throws Exception {
        for (String tk : new String[]{"gv01", "ph01"}) {
            mvc.perform(get("/api/admin/giao-vien").header("Authorization", "Bearer " + token(tk, "123456")))
                    .andExpect(status().isForbidden());
        }
    }
}
