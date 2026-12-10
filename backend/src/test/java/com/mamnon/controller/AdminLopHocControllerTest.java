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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Ngày 3: năm học, khối lớp, lớp học, phân công giáo viên.
 * Dữ liệu tạo thêm dùng năm 2099 cho dễ nhận biết; @Transactional => rollback sau mỗi test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminLopHocControllerTest {

    private static final String CHU_NHIEM = "Giáo viên chủ nhiệm";
    private static final String GV_PHU = "Giáo viên phụ";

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

    private Integer id(ResultActions r, String path) throws Exception {
        return JsonPath.read(r.andReturn().getResponse().getContentAsString(), path);
    }

    private Integer maLop(String tenLop) {
        return jdbc.queryForObject("SELECT MaLop FROM LopHoc WHERE TenLop = ? AND MaNamHoc = ?", Integer.class,
                tenLop, namHienHanh);
    }

    private Integer maGiaoVien(String tenDangNhap) {
        return jdbc.queryForObject("""
                SELECT g.MaGiaoVien FROM GiaoVien g JOIN TaiKhoan t ON t.MaTaiKhoan = g.MaTaiKhoan
                WHERE t.TenDangNhap = ?""", Integer.class, tenDangNhap);
    }

    private Integer taoLop(String ten, Integer maNamHoc) throws Exception {
        return id(goi(post("/api/admin/lop-hoc"),
                "{\"tenLop\":\"%s\",\"maKhoi\":4,\"maNamHoc\":%d,\"siSoToiDa\":20,\"phongHoc\":\"P.999\"}"
                        .formatted(ten, maNamHoc)).andExpect(status().isCreated()), "$.data.maLop");
    }

    private ResultActions phanCong(Integer maLop, Integer maGv, String vaiTro) throws Exception {
        return goi(post("/api/admin/lop-hoc/" + maLop + "/phan-cong"),
                "{\"maGiaoVien\":%d,\"vaiTroLop\":\"%s\"}".formatted(maGv, vaiTro));
    }

    // ------------------------------------------------------------ Năm học

    @Test
    void taoNamHoc_ChongLanVoiNamHienCo_409() throws Exception {
        goi(post("/api/admin/nam-hoc"),
                "{\"tenNamHoc\":\"2027-2028\",\"ngayBatDau\":\"2027-05-01\",\"ngayKetThuc\":\"2028-05-31\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("chồng lấn")));
    }

    @Test
    void taoNamHoc_SaiTenHoacSaiNgay_400() throws Exception {
        goi(post("/api/admin/nam-hoc"),
                "{\"tenNamHoc\":\"2099-2101\",\"ngayBatDau\":\"2099-09-01\",\"ngayKetThuc\":\"2100-05-31\"}")
                .andExpect(status().isBadRequest());
        goi(post("/api/admin/nam-hoc"),
                "{\"tenNamHoc\":\"2099-2100\",\"ngayBatDau\":\"2100-05-31\",\"ngayKetThuc\":\"2099-09-01\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ngày kết thúc phải sau ngày bắt đầu"));
        goi(post("/api/admin/nam-hoc"), "{\"tenNamHoc\":\"nam sau\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tenNamHoc").exists());
    }

    @Test
    void datNamHienHanh_LuonChiCoMotNam() throws Exception {
        Integer moi = id(goi(post("/api/admin/nam-hoc"),
                "{\"tenNamHoc\":\"2099-2100\",\"ngayBatDau\":\"2099-09-01\",\"ngayKetThuc\":\"2100-05-31\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.dangHienHanh").value(false)), "$.data.maNamHoc");

        goi(put("/api/admin/nam-hoc/" + moi + "/hien-hanh"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dangHienHanh").value(true));
        entityManager.flush();
        assertThat(jdbc.queryForList("SELECT MaNamHoc FROM NamHoc WHERE DangHienHanh = 1", Integer.class))
                .containsExactly(moi);

        // Danh sách lớp mặc định theo năm hiện hành mới (chưa có lớp nào)
        goi(get("/api/admin/lop-hoc"), null).andExpect(jsonPath("$.data", hasSize(0)));
        // Năm hiện hành không xóa được; năm cũ có lớp cũng không xóa được
        goi(delete("/api/admin/nam-hoc/" + moi), null).andExpect(status().isConflict());
        goi(delete("/api/admin/nam-hoc/" + namHienHanh), null).andExpect(status().isConflict());
    }

    @Test
    void xoaNamHocTrong_ThanhCong() throws Exception {
        Integer moi = id(goi(post("/api/admin/nam-hoc"),
                "{\"tenNamHoc\":\"2099-2100\",\"ngayBatDau\":\"2099-09-01\",\"ngayKetThuc\":\"2100-05-31\"}"),
                "$.data.maNamHoc");
        goi(delete("/api/admin/nam-hoc/" + moi), null).andExpect(status().isOk());
        goi(get("/api/admin/nam-hoc"), null).andExpect(jsonPath("$.data[*].maNamHoc", not(hasItem(moi))));
    }

    // ------------------------------------------------------------ Khối lớp

    @Test
    void khoiLop_SaiDoTuoi_400_TrungTen_409_DangCoLop_KhongXoaDuoc() throws Exception {
        goi(put("/api/admin/khoi-lop/4"), "{\"tenKhoi\":\"Khối Lá\",\"doTuoiTu\":60,\"doTuoiDen\":50}")
                .andExpect(status().isBadRequest());
        goi(put("/api/admin/khoi-lop/4"), "{\"tenKhoi\":\"Khối Chồi\",\"doTuoiTu\":60,\"doTuoiDen\":72}")
                .andExpect(status().isConflict());
        goi(delete("/api/admin/khoi-lop/4"), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("đã có lớp")));
    }

    // ------------------------------------------------------------ Lớp học

    @Test
    void danhSachLopNamHienHanh_CoSiSoVaChuNhiemDungDau() throws Exception {
        goi(get("/api/admin/lop-hoc"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(4)))
                .andExpect(jsonPath("$.data[3].tenLop").value("Lá 1"))
                .andExpect(jsonPath("$.data[3].siSo", greaterThan(0)))
                .andExpect(jsonPath("$.data[2].tenLop").value("Chồi 1"))
                .andExpect(jsonPath("$.data[2].giaoVien", hasSize(2)))
                .andExpect(jsonPath("$.data[2].giaoVien[0].vaiTroLop").value(CHU_NHIEM));
    }

    @Test
    void taoLop_TrungTenTrongNam_409() throws Exception {
        goi(post("/api/admin/lop-hoc"),
                "{\"tenLop\":\"Lá 1\",\"maKhoi\":4,\"maNamHoc\":%d,\"siSoToiDa\":20}".formatted(namHienHanh))
                .andExpect(status().isConflict());
    }

    @Test
    void suaLop_SiSoToiDaNhoHonSoTreDangHoc_400() throws Exception {
        goi(put("/api/admin/lop-hoc/" + maLop("Lá 1")), "{\"tenLop\":\"Lá 1\",\"maKhoi\":4,\"siSoToiDa\":1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("sĩ số tối đa không được nhỏ hơn")));
    }

    @Test
    void xoaLop_DangCoTre_409_LopTrong_XoaDuocKemPhanCong() throws Exception {
        goi(delete("/api/admin/lop-hoc/" + maLop("Lá 1")), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("hồ sơ trẻ")));

        Integer lopMoi = taoLop("Lá 2099", namHienHanh);
        phanCong(lopMoi, maGiaoVien("gv03"), GV_PHU).andExpect(status().isCreated());
        goi(delete("/api/admin/lop-hoc/" + lopMoi), null).andExpect(status().isOk());
        entityManager.flush();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM PhanCongGiangDay WHERE MaLop = ?", Integer.class, lopMoi))
                .isZero();
    }

    // ------------------------------------------------------------ Phân công

    @Test
    void phanCong_LopDaCoChuNhiem_409() throws Exception {
        phanCong(maLop("Lá 1"), maGiaoVien("gv03"), CHU_NHIEM)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("đã có giáo viên chủ nhiệm")));
    }

    @Test
    void phanCong_GiaoVienDaChuNhiemLopKhacCungNam_409() throws Exception {
        Integer lopMoi = taoLop("Lá 2099", namHienHanh);
        phanCong(lopMoi, maGiaoVien("gv02"), CHU_NHIEM)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("đã chủ nhiệm lớp Chồi 1")));
        // Làm giáo viên phụ thì vẫn được
        phanCong(lopMoi, maGiaoVien("gv02"), GV_PHU).andExpect(status().isCreated());
    }

    @Test
    void phanCong_TrungGiaoVienTrongLop_409() throws Exception {
        phanCong(maLop("Chồi 1"), maGiaoVien("gv01"), GV_PHU)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("đã được phân công")));
    }

    @Test
    void phanCong_GiaoVienBiKhoa_400_VaiTroSai_400() throws Exception {
        jdbc.update("UPDATE TaiKhoan SET TrangThai = 0 WHERE TenDangNhap = 'gv04'");
        Integer lopMoi = taoLop("Lá 2099", namHienHanh);
        phanCong(lopMoi, maGiaoVien("gv04"), GV_PHU)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("đang bị khóa")));
        phanCong(lopMoi, maGiaoVien("gv03"), "Hiệu trưởng")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.vaiTroLop").exists());
    }

    @Test
    void phanCongRoiHuy_DanhSachPhanCongCapNhat() throws Exception {
        Integer lopMoi = taoLop("Lá 2099", namHienHanh);
        Integer maPc = id(phanCong(lopMoi, maGiaoVien("gv03"), GV_PHU)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.hoTenGiaoVien").isString()), "$.data.maPhanCong");
        goi(get("/api/admin/lop-hoc/" + lopMoi + "/phan-cong"), null).andExpect(jsonPath("$.data", hasSize(1)));

        goi(delete("/api/admin/phan-cong/" + maPc), null).andExpect(status().isOk());
        goi(get("/api/admin/lop-hoc/" + lopMoi + "/phan-cong"), null).andExpect(jsonPath("$.data", hasSize(0)));
        goi(delete("/api/admin/phan-cong/" + maPc), null).andExpect(status().isNotFound());
    }
}
