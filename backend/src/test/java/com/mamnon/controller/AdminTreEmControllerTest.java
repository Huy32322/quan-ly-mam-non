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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Ngày 4: hồ sơ trẻ, xếp lớp (sĩ số, độ tuổi), chuyển lớp / lên lớp, trạng thái học, ảnh đại diện.
 * @Transactional => rollback; ảnh ghi vào target/test-uploads (mvn clean sẽ xóa).
 */
@SpringBootTest(properties = "app.upload.thu-muc=target/test-uploads")
@AutoConfigureMockMvc
@Transactional
class AdminTreEmControllerTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13, 'I', 'H', 'D', 'R'};

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManager entityManager;

    private String admin;
    private Integer namHienHanh;

    @BeforeEach
    void chuanBi() throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"dinhDanh\":\"admin\",\"matKhau\":\"123456\"}")).andReturn();
        admin = JsonPath.read(r.getResponse().getContentAsString(), "$.data.accessToken");
        namHienHanh = jdbc.queryForObject("SELECT MaNamHoc FROM NamHoc WHERE DangHienHanh = 1", Integer.class);
    }

    private ResultActions goi(MockHttpServletRequestBuilder req, String json) throws Exception {
        req.header("Authorization", "Bearer " + admin);
        if (json != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(req);
    }

    private Integer maLop(String tenLop) {
        return jdbc.queryForObject("SELECT MaLop FROM LopHoc WHERE TenLop = ? AND MaNamHoc = ?", Integer.class, tenLop, namHienHanh);
    }

    /** Đổi sĩ số tối đa bằng SQL rồi xóa cache của EntityManager (test chạy chung 1 transaction với các request). */
    private void datSiSoToiDa(String tenLop, int siSo) {
        entityManager.flush();
        jdbc.update("UPDATE LopHoc SET SiSoToiDa = ? WHERE MaLop = ?", siSo, maLop(tenLop));
        entityManager.clear();
    }

    private Integer maPhuHuynh(String tenDangNhap) {
        return jdbc.queryForObject("""
                SELECT p.MaPhuHuynh FROM PhuHuynh p JOIN TaiKhoan t ON t.MaTaiKhoan = p.MaTaiKhoan
                WHERE t.TenDangNhap = ?""", Integer.class, tenDangNhap);
    }

    private Integer maTreDau(String tenLop) {
        return jdbc.queryForObject("SELECT MIN(MaTre) FROM TreEm WHERE MaLopHienTai = ?", Integer.class, maLop(tenLop));
    }

    private String treJson(String hoTen, String ngaySinh, Integer maLop, boolean boQua) {
        return """
                {"hoTen":"%s","biDanh":"Bin","ngaySinh":"%s","gioiTinh":"Nam","tienSuDiUng":"Tôm",
                 "nguoiDuaDonChoPhep":"Bà ngoại","maPhuHuynh":%d,"maLop":%d,"boQuaCanhBaoTuoi":%s}"""
                .formatted(hoTen, ngaySinh, maPhuHuynh("ph05"), maLop, boQua);
    }

    // ------------------------------------------------------------ Danh sách

    @Test
    void danhSach_LocTheoLop_TimTheoSdtPhuHuynh() throws Exception {
        goi(get("/api/admin/tre-em").param("maLop", maLop("Lá 1").toString()), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tongSo").value(8))
                .andExpect(jsonPath("$.data.items[0].tenLop").value("Lá 1"))
                .andExpect(jsonPath("$.data.items[0].sdtPhuHuynh").isString());
        goi(get("/api/admin/tre-em").param("tuKhoa", "0912000001"), null)
                .andExpect(jsonPath("$.data.tongSo").value(2))
                .andExpect(jsonPath("$.data.items[*].tenPhuHuynh", everyItem(is("Nguyễn Văn Hùng"))));
        goi(get("/api/admin/tre-em").param("maNamHoc", namHienHanh.toString()).param("kichThuoc", "100"), null)
                .andExpect(jsonPath("$.data.tongSo").value(30));
    }

    // ------------------------------------------------------------ Tạo / sửa

    @Test
    void taoTre_SinhMaHocSinhTiepTheo_TrangThaiDangHoc() throws Exception {
        goi(post("/api/admin/tre-em"), treJson("Trần Gia Bảo", "2021-04-10", maLop("Lá 1"), false))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.maHocSinh").value("HS2026031"))
                .andExpect(jsonPath("$.data.trangThaiHoc").value("Đang học"))
                .andExpect(jsonPath("$.data.tenLop").value("Lá 1"))
                .andExpect(jsonPath("$.data.tenPhuHuynh").isString())
                .andExpect(jsonPath("$.data.tienSuDiUng").value("Tôm"));
    }

    @Test
    void maHocSinh_SoSanhTheoSo_KhongTheoChuoi() throws Exception {
        // Theo chuỗi thì "HS2026999" > "HS20261000" => sinh trùng. Phải so sánh theo số.
        Integer ph = maPhuHuynh("ph05");
        Integer lop = maLop("Lá 1");
        jdbc.update("UPDATE LopHoc SET SiSoToiDa = 40 WHERE MaLop = ?", lop);
        jdbc.update("""
                INSERT INTO TreEm (MaHocSinh, HoTen, NgaySinh, GioiTinh, MaPhuHuynh, MaLopHienTai)
                VALUES ('HS2026999', N'Mã 999', '2021-01-01', N'Nam', ?, ?), ('HS20261000', N'Mã 1000', '2021-01-01', N'Nam', ?, ?)""",
                ph, lop, ph, lop);
        goi(post("/api/admin/tre-em"), treJson("Bé Mới", "2021-02-02", lop, false))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.maHocSinh").value("HS20261001"));
    }

    @Test
    void taoTre_LechDoTuoi_CanhBao409_XacNhanThiTaoDuoc() throws Exception {
        // Sinh 2023 => 3 tuổi trong năm học 2026-2027, không phải Khối Lá (5-6 tuổi)
        goi(post("/api/admin/tre-em"), treJson("Bé Nhỏ", "2023-05-05", maLop("Lá 1"), false))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.canhBao").value("LECH_TUOI"))
                .andExpect(jsonPath("$.message", containsString("Khối Lá")))
                .andExpect(jsonPath("$.message", containsString("sinh năm 2023, 3 tuổi")));
        goi(post("/api/admin/tre-em"), treJson("Bé Nhỏ", "2023-05-05", maLop("Lá 1"), true))
                .andExpect(status().isCreated());
    }

    @Test
    void taoTre_LopDaDu_409() throws Exception {
        datSiSoToiDa("Lá 1", 8);
        goi(post("/api/admin/tre-em"), treJson("Bé Thừa", "2021-04-10", maLop("Lá 1"), false))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("8/8 trẻ, chỉ còn 0 chỗ trống")));
    }

    @Test
    void taoTre_ThieuThongTin_400TheoTungTruong() throws Exception {
        goi(post("/api/admin/tre-em"), "{\"hoTen\":\"\",\"gioiTinh\":\"Khác\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.hoTen").exists())
                .andExpect(jsonPath("$.errors.gioiTinh").exists())
                .andExpect(jsonPath("$.errors.maLop").value("Vui lòng chọn lớp"));
    }

    @Test
    void suaTre_DoiPhuHuynhVaThongTin_GiuNguyenMaHocSinh() throws Exception {
        Integer maTre = maTreDau("Lá 1");
        String maHs = jdbc.queryForObject("SELECT MaHocSinh FROM TreEm WHERE MaTre = ?", String.class, maTre);
        String json = """
                {"hoTen":"Tên Đã Sửa","ngaySinh":"%s","gioiTinh":"Nữ","tienSuDiUng":"Sữa bò",
                 "maPhuHuynh":%d,"maLop":%d}""".formatted(
                jdbc.queryForObject("SELECT NgaySinh FROM TreEm WHERE MaTre = ?", String.class, maTre),
                maPhuHuynh("ph10"), maLop("Lá 1"));
        goi(put("/api/admin/tre-em/" + maTre), json)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hoTen").value("Tên Đã Sửa"))
                .andExpect(jsonPath("$.data.maHocSinh").value(maHs))
                .andExpect(jsonPath("$.data.maPhuHuynh").value(maPhuHuynh("ph10")));
    }

    // ------------------------------------------------------------ Chuyển lớp / lên lớp

    @Test
    void chuyenLop_LechTuoiCanXacNhan_VuotSiSo409() throws Exception {
        Integer tre1 = maTreDau("Chồi 1");
        Integer tre2 = jdbc.queryForObject("SELECT MAX(MaTre) FROM TreEm WHERE MaLopHienTai = ?", Integer.class, maLop("Chồi 1"));
        String body = "{\"dsMaTre\":[%d,%d],\"maLopDich\":%d,\"boQuaCanhBaoTuoi\":%s}";

        goi(post("/api/admin/tre-em/chuyen-lop"), body.formatted(tre1, tre2, maLop("Lá 1"), false))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.canhBao").value("LECH_TUOI"));

        datSiSoToiDa("Lá 1", 9);
        goi(post("/api/admin/tre-em/chuyen-lop"), body.formatted(tre1, tre2, maLop("Lá 1"), true))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("chỉ còn 1 chỗ trống")));

        datSiSoToiDa("Lá 1", 25);
        goi(post("/api/admin/tre-em/chuyen-lop"), body.formatted(tre1, tre2, maLop("Lá 1"), true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].tenLop", everyItem(is("Lá 1"))));
        entityManager.flush();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM TreEm WHERE MaLopHienTai = ?", Integer.class, maLop("Lá 1")))
                .isEqualTo(10);
    }

    @Test
    void lenLop_SangLopNamHocMoi_GiuMaHocSinh() throws Exception {
        jdbc.update("INSERT INTO NamHoc (TenNamHoc, NgayBatDau, NgayKetThuc) VALUES (N'2027-2028', '2027-09-05', '2028-05-31')");
        Integer namMoi = jdbc.queryForObject("SELECT MaNamHoc FROM NamHoc WHERE TenNamHoc = N'2027-2028'", Integer.class);
        jdbc.update("INSERT INTO LopHoc (TenLop, MaKhoi, MaNamHoc, SiSoToiDa) VALUES (N'Lá 2027', 4, ?, 25)", namMoi);
        Integer lopMoi = jdbc.queryForObject("SELECT MaLop FROM LopHoc WHERE TenLop = N'Lá 2027'", Integer.class);
        // Trẻ Chồi 1 (sinh 2022) sang năm 2027-2028 là 5 tuổi => đúng tuổi Khối Lá, không cần xác nhận
        Integer tre = maTreDau("Chồi 1");
        String maHs = jdbc.queryForObject("SELECT MaHocSinh FROM TreEm WHERE MaTre = ?", String.class, tre);

        goi(post("/api/admin/tre-em/chuyen-lop"), "{\"dsMaTre\":[%d],\"maLopDich\":%d}".formatted(tre, lopMoi))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].tenLop").value("Lá 2027"))
                .andExpect(jsonPath("$.data[0].tenNamHoc").value("2027-2028"))
                .andExpect(jsonPath("$.data[0].maHocSinh").value(maHs));
    }

    // ------------------------------------------------------------ Trạng thái học

    @Test
    void totNghiep_GiamSiSo_KhongChuyenLopDuoc_DiHocLaiKhiLopDayThi409() throws Exception {
        Integer tre = maTreDau("Lá 1");
        goi(patch("/api/admin/tre-em/trang-thai"), "{\"dsMaTre\":[%d],\"trangThaiHoc\":\"Đã tốt nghiệp\"}".formatted(tre))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].trangThaiHoc").value("Đã tốt nghiệp"));
        goi(get("/api/admin/lop-hoc"), null)
                .andExpect(jsonPath("$.data[?(@.tenLop == 'Lá 1')].siSo", contains(7)));

        goi(post("/api/admin/tre-em/chuyen-lop"), "{\"dsMaTre\":[%d],\"maLopDich\":%d}".formatted(tre, maLop("Chồi 1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Chỉ chuyển được trẻ đang học")));

        datSiSoToiDa("Lá 1", 7);
        goi(patch("/api/admin/tre-em/trang-thai"), "{\"dsMaTre\":[%d],\"trangThaiHoc\":\"Đang học\"}".formatted(tre))
                .andExpect(status().isConflict());
        goi(patch("/api/admin/tre-em/trang-thai"), "{\"dsMaTre\":[%d],\"trangThaiHoc\":\"Nghỉ hẳn\"}".formatted(tre))
                .andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------ Ảnh đại diện

    @Test
    void taiAnhDaiDien_LuuFile_XemDuocKhongCanToken() throws Exception {
        Integer tre = maTreDau("Lá 1");
        MvcResult r = mvc.perform(multipart("/api/admin/tre-em/" + tre + "/anh-dai-dien")
                        .file(new MockMultipartFile("file", "be.png", "image/png", PNG))
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.anhDaiDien", startsWith("/uploads/tre-em/")))
                .andExpect(jsonPath("$.data.anhDaiDien", endsWith(".png")))
                .andReturn();
        String url = JsonPath.read(r.getResponse().getContentAsString(), "$.data.anhDaiDien");
        assertThat(Files.readAllBytes(Path.of("target/test-uploads", url.substring("/uploads/".length())))).isEqualTo(PNG);

        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(content().bytes(PNG));
    }

    @Test
    void taiAnh_KhongPhaiAnhHoacThieuFile_400() throws Exception {
        Integer tre = maTreDau("Lá 1");
        mvc.perform(multipart("/api/admin/tre-em/" + tre + "/anh-dai-dien")
                        .file(new MockMultipartFile("file", "virus.png", "image/png", "<html>hack</html>".getBytes()))
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Chỉ nhận ảnh JPG, PNG hoặc WEBP"));
        mvc.perform(multipart("/api/admin/tre-em/" + tre + "/anh-dai-dien").header("Authorization", "Bearer " + admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Vui lòng chọn ảnh"));
    }

    @Test
    void giaoVienKhongGoiDuocApiHoSoTreCuaAdmin() throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"dinhDanh\":\"gv01\",\"matKhau\":\"123456\"}")).andReturn();
        String gv = JsonPath.read(r.getResponse().getContentAsString(), "$.data.accessToken");
        mvc.perform(get("/api/admin/tre-em").header("Authorization", "Bearer " + gv)).andExpect(status().isForbidden());
        mvc.perform(get("/uploads/khong-co.png")).andExpect(status().isNotFound());
    }
}
