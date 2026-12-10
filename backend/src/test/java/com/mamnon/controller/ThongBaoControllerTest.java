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

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Ngày 6: hộp thư thông báo (mọi vai trò) + thông báo điểm danh tới phụ huynh.
 * Chỉ báo khi điểm danh HÔM NAY và trạng thái thật sự đổi; trả trẻ chỉ báo lần đầu.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ThongBaoControllerTest {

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
    private Integer tkPh01;

    @BeforeEach
    void chuanBi() {
        homNay = LocalDate.now(clock);
        lopLa1 = jdbc.queryForObject("""
                SELECT l.MaLop FROM LopHoc l JOIN NamHoc n ON n.MaNamHoc = l.MaNamHoc
                WHERE l.TenLop = N'Lá 1' AND n.DangHienHanh = 1""", Integer.class);
        khang = jdbc.queryForObject("SELECT MaTre FROM TreEm WHERE HoTen = N'Nguyễn Minh Khang'", Integer.class);
        tkPh01 = jdbc.queryForObject("SELECT MaTaiKhoan FROM TaiKhoan WHERE TenDangNhap = 'ph01'", Integer.class);
        // Bắt đầu từ trạng thái "chưa điểm danh hôm nay" (dù máy dev đã bấm thử) - rollback sau test
        jdbc.update("DELETE FROM DiemDanh WHERE MaTre = ? AND NgayDiemDanh = ?", khang, homNay);
    }

    private String tk(String dinhDanh) throws Exception {
        if (!token.containsKey(dinhDanh)) {
            MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"dinhDanh\":\"%s\",\"matKhau\":\"123456\"}".formatted(dinhDanh))).andReturn();
            token.put(dinhDanh, JsonPath.read(r.getResponse().getContentAsString(), "$.data.accessToken"));
        }
        return token.get(dinhDanh);
    }

    private ResultActions goi(String ai, MockHttpServletRequestBuilder req, String json) throws Exception {
        req.header("Authorization", "Bearer " + tk(ai));
        if (json != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(req);
    }

    private ResultActions diemDanhKhang(LocalDate ngay, String trangThai, String gioDen) throws Exception {
        String gio = gioDen == null ? "" : ",\"gioDen\":\"%s\"".formatted(gioDen);
        return goi("gv01", put("/api/giao-vien/lop/" + lopLa1 + "/diem-danh"),
                "{\"ngay\":\"%s\",\"ds\":[{\"maTre\":%d,\"trangThai\":\"%s\"%s}]}".formatted(ngay, khang, trangThai, gio));
    }

    /** Thông báo điểm danh của ph01 có nhắc tới bé Khang, mới nhất trước. */
    private List<String> thuDiemDanhPh01() {
        entityManager.flush();
        return jdbc.queryForList("""
                SELECT TieuDe FROM ThongBao WHERE MaNguoiNhan = ? AND LoaiThongBao = N'DiemDanh'
                  AND NoiDung LIKE N'%Nguyễn Minh Khang%' AND NgayTao >= DATEADD(MINUTE, -5, SYSDATETIME())
                ORDER BY MaThongBao DESC""", String.class, tkPh01);
    }

    @Test
    void diemDanhHomNay_BaoPhuHuynh_ChiKhiTrangThaiDoi() throws Exception {
        int truoc = thuDiemDanhPh01().size();

        diemDanhKhang(homNay, "Có mặt", "07:40").andExpect(status().isOk());
        List<String> thu = thuDiemDanhPh01();
        assertThat(thu).hasSize(truoc + 1);
        assertThat(thu.getFirst()).isEqualTo("Nguyễn Minh Khang đã đến lớp");
        assertThat(jdbc.queryForObject("SELECT TOP 1 NoiDung FROM ThongBao WHERE MaNguoiNhan = ? ORDER BY MaThongBao DESC",
                String.class, tkPh01)).contains("lúc 07:40").contains("Lá 1");

        // Lưu lại cùng trạng thái (VD: chỉ sửa giờ) -> không làm phiền phụ huynh
        diemDanhKhang(homNay, "Có mặt", "07:45").andExpect(status().isOk());
        assertThat(thuDiemDanhPh01()).hasSize(truoc + 1);

        diemDanhKhang(homNay, "Vắng không phép", null).andExpect(status().isOk());
        assertThat(thuDiemDanhPh01()).hasSize(truoc + 2).first().isEqualTo("Nguyễn Minh Khang vắng mặt hôm nay");

        // Ngày cũ: không báo
        diemDanhKhang(homNay.minusDays(1), "Vắng có phép", null);
        assertThat(thuDiemDanhPh01()).hasSize(truoc + 2);
    }

    @Test
    void traTre_ChiBaoLanDau() throws Exception {
        diemDanhKhang(homNay, "Có mặt", "07:30").andExpect(status().isOk());
        int sau = thuDiemDanhPh01().size();
        String url = "/api/giao-vien/lop/" + lopLa1 + "/diem-danh/" + khang + "/tra-tre";

        goi("gv01", put(url), "{\"ngay\":\"%s\",\"gioVe\":\"23:58\",\"nguoiDon\":\"Mẹ\"}".formatted(homNay))
                .andExpect(status().isOk());
        assertThat(thuDiemDanhPh01()).hasSize(sau + 1).first().isEqualTo("Nguyễn Minh Khang đã được đón về");
        assertThat(jdbc.queryForObject("SELECT TOP 1 NoiDung FROM ThongBao WHERE MaNguoiNhan = ? ORDER BY MaThongBao DESC",
                String.class, tkPh01)).contains("được Mẹ đón lúc 23:58");

        goi("gv01", put(url), "{\"ngay\":\"%s\",\"gioVe\":\"23:59\",\"nguoiDon\":\"Bố\"}".formatted(homNay))
                .andExpect(status().isOk());
        assertThat(thuDiemDanhPh01()).hasSize(sau + 1);
    }

    @Test
    void phuHuynhXemCon_CoDiemDanhHomNay() throws Exception {
        goi("ph01", get("/api/phu-huynh/con"), null)
                .andExpect(jsonPath("$.data[?(@.maTre == %d)].diemDanhHomNay".formatted(khang)).value(contains(nullValue())));
        diemDanhKhang(homNay, "Có mặt", "07:35").andExpect(status().isOk());
        entityManager.flush();
        entityManager.clear();
        goi("ph01", get("/api/phu-huynh/con"), null)
                .andExpect(jsonPath("$.data[?(@.maTre == %d)].diemDanhHomNay.trangThai".formatted(khang)).value(contains("Có mặt")))
                .andExpect(jsonPath("$.data[?(@.maTre == %d)].diemDanhHomNay.gioDen".formatted(khang)).value(contains("07:35")));
    }

    @Test
    void hopThu_DemChuaDoc_DanhDauDaDoc() throws Exception {
        diemDanhKhang(homNay, "Có mặt", "07:40").andExpect(status().isOk());
        entityManager.flush();
        Integer maTb = jdbc.queryForObject("SELECT TOP 1 MaThongBao FROM ThongBao WHERE MaNguoiNhan = ? ORDER BY MaThongBao DESC",
                Integer.class, tkPh01);

        goi("ph01", get("/api/thong-bao/cua-toi?kichThuoc=5"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].maThongBao").value(maTb))
                .andExpect(jsonPath("$.data.items[0].tieuDe").value("Nguyễn Minh Khang đã đến lớp"))
                .andExpect(jsonPath("$.data.items[0].loaiThongBao").value("DiemDanh"))
                .andExpect(jsonPath("$.data.items[0].daDoc").value(false))
                .andExpect(jsonPath("$.data.items[0].ngayTao").value(matchesPattern("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}")))
                .andExpect(jsonPath("$.data.kichThuoc").value(5))
                .andExpect(jsonPath("$.data.items[0].nguoiNhan").doesNotExist());
        long chuaDoc = ((Number) JsonPath.read(goi("ph01", get("/api/thong-bao/chua-doc"), null)
                .andReturn().getResponse().getContentAsString(), "$.data.soLuong")).longValue();
        assertThat(chuaDoc).isPositive();

        // Người khác đánh dấu thông báo của ph01: 404 (không lộ là có tồn tại), không đổi gì
        goi("ph02", patch("/api/thong-bao/" + maTb + "/da-doc"), null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Không tìm thấy thông báo"));
        goi("ph01", patch("/api/thong-bao/999999999/da-doc"), null).andExpect(status().isNotFound());

        goi("ph01", patch("/api/thong-bao/" + maTb + "/da-doc"), null).andExpect(status().isOk());
        goi("ph01", get("/api/thong-bao/chua-doc"), null).andExpect(jsonPath("$.data.soLuong").value((int) chuaDoc - 1));

        goi("ph01", patch("/api/thong-bao/da-doc-tat-ca"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soLuong").value((int) chuaDoc - 1));
        goi("ph01", get("/api/thong-bao/chua-doc"), null).andExpect(jsonPath("$.data.soLuong").value(0));
    }

    @Test
    void hopThu_CanDangNhap_KiemTraThamSo() throws Exception {
        mvc.perform(get("/api/thong-bao/cua-toi")).andExpect(status().isUnauthorized());
        goi("gv01", get("/api/thong-bao/cua-toi"), null).andExpect(status().isOk());
        goi("admin", get("/api/thong-bao/chua-doc"), null).andExpect(status().isOk());
        goi("ph01", get("/api/thong-bao/cua-toi?kichThuoc=1000"), null).andExpect(status().isBadRequest());
    }
}
