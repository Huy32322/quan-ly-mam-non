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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Ngày 5: giáo viên xem lớp được phân công + điểm danh đến/về, ăn bán trú, bảng tháng;
 * phụ huynh xem điểm danh của con; chặn truy cập lớp / trẻ không thuộc quyền (IDOR).
 * Dữ liệu mẫu có điểm danh các ngày học 01-09/12/2026 (02_seed_demo.sql).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GiaoVienDiemDanhControllerTest {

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

    @BeforeEach
    void chuanBi() {
        homNay = LocalDate.now(clock);
        // Các test giả định lớp Lá 1 (mã 4) chưa điểm danh hôm nay; khi chạy demo có thể đã điểm danh thật.
        // Xóa trong transaction của test (rollback sau test), dữ liệu thật giữ nguyên.
        jdbc.update("DELETE FROM DiemDanh WHERE MaLop = 4 AND NgayDiemDanh = ?", homNay);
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

    private Integer maLop(String tenLop) {
        return jdbc.queryForObject("""
                SELECT l.MaLop FROM LopHoc l JOIN NamHoc n ON n.MaNamHoc = l.MaNamHoc
                WHERE l.TenLop = ? AND n.DangHienHanh = 1""", Integer.class, tenLop);
    }

    private Integer maTre(String hoTen) {
        return jdbc.queryForObject("SELECT MaTre FROM TreEm WHERE HoTen = ?", Integer.class, hoTen);
    }

    private String diemDanh(String ngay, String... muc) {
        return "{\"ngay\":\"%s\",\"ds\":[%s]}".formatted(ngay, String.join(",", muc));
    }

    // ------------------------------------------------------------ Lớp của tôi

    @Test
    void lopCuaToi_ChuNhiemVaGiaoVienPhu_ThongKeHomNay() throws Exception {
        goi("gv01", get("/api/giao-vien/lop"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].tenLop").value("Lá 1"))
                .andExpect(jsonPath("$.data[0].vaiTroLop").value("Giáo viên chủ nhiệm"))
                .andExpect(jsonPath("$.data[0].siSo").value(8))
                .andExpect(jsonPath("$.data[0].chuaDiemDanh").value(8))
                .andExpect(jsonPath("$.data[1].tenLop").value("Chồi 1"))
                .andExpect(jsonPath("$.data[1].vaiTroLop").value("Giáo viên phụ"));
        goi("gv01", get("/api/giao-vien/lop/" + maLop("Lá 1") + "/tre"), null)
                .andExpect(jsonPath("$.data.length()").value(8))
                .andExpect(jsonPath("$.data[?(@.hoTen == 'Nguyễn Minh Khang')].tienSuDiUng").value(contains("Dị ứng tôm, cua")))
                .andExpect(jsonPath("$.data[?(@.hoTen == 'Nguyễn Minh Khang')].sdtPhuHuynh").value(contains("0912000001")));
    }

    // ------------------------------------------------------------ Quyền (IDOR)

    @Test
    void khongPhuTrachLop_403_KeCaLopKhongTonTai() throws Exception {
        Integer mam1 = maLop("Mầm 1"); // lớp của gv03
        goi("gv01", get("/api/giao-vien/lop/" + mam1 + "/diem-danh"), null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Bạn không phụ trách lớp này"));
        goi("gv01", get("/api/giao-vien/lop/" + mam1 + "/tre"), null).andExpect(status().isForbidden());
        goi("gv01", put("/api/giao-vien/lop/" + mam1 + "/diem-danh"),
                diemDanh(homNay.toString(), "{\"maTre\":%d,\"trangThai\":\"Có mặt\"}".formatted(maTre("Phạm Đức Huy"))))
                .andExpect(status().isForbidden());
        goi("gv01", get("/api/giao-vien/lop/999999/diem-danh"), null).andExpect(status().isForbidden());
        // Giáo viên phụ vẫn được điểm danh lớp mình dạy phụ
        goi("gv01", get("/api/giao-vien/lop/" + maLop("Chồi 1") + "/diem-danh"), null).andExpect(status().isOk());
        // Sai vai trò: chặn từ tầng URL
        goi("ph01", get("/api/giao-vien/lop"), null).andExpect(status().isForbidden());
        goi("admin", get("/api/giao-vien/lop"), null).andExpect(status().isForbidden());
    }

    @Test
    void guiTreLopKhacVaoLopMinh_400() throws Exception {
        goi("gv01", put("/api/giao-vien/lop/" + maLop("Lá 1") + "/diem-danh"),
                diemDanh(homNay.toString(), "{\"maTre\":%d,\"trangThai\":\"Có mặt\"}".formatted(maTre("Phạm Đức Huy"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("không đang học lớp Lá 1")));
        entityManager.flush();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM DiemDanh WHERE NgayDiemDanh = ?", Integer.class, homNay))
                .isZero();
    }

    // ------------------------------------------------------------ Điểm danh đến

    @Test
    void bangNgay_SapTheoTen_ChuaDiemDanh() throws Exception {
        goi("gv01", get("/api/giao-vien/lop/" + maLop("Lá 1") + "/diem-danh"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ngay").value(homNay.toString()))
                .andExpect(jsonPath("$.data.choPhepSua").value(true))
                .andExpect(jsonPath("$.data.chuaDiemDanh").value(8))
                // Sắp theo tên như sổ điểm danh: Anh, Bảo, Hưng, Khang, Minh, Nam, Thư, Vy
                .andExpect(jsonPath("$.data.ds[0].tre.hoTen").value("Phạm Minh Anh"))
                .andExpect(jsonPath("$.data.ds[1].tre.hoTen").value("Lê Gia Bảo"))
                .andExpect(jsonPath("$.data.ds[7].tre.hoTen").value("Bùi Thảo Vy"))
                .andExpect(jsonPath("$.data.ds[0].trangThai").doesNotExist());
    }

    @Test
    void luuDiemDanh_VangKhongAn_CoMatLayGioHienTai_SuaLaiKhongTaoDongMoi() throws Exception {
        String url = "/api/giao-vien/lop/" + maLop("Lá 1") + "/diem-danh";
        Integer anh = maTre("Phạm Minh Anh");
        Integer bao = maTre("Lê Gia Bảo");
        Integer vy = maTre("Bùi Thảo Vy");
        goi("gv01", put(url), diemDanh(homNay.toString(),
                "{\"maTre\":%d,\"trangThai\":\"Có mặt\"}".formatted(anh),
                "{\"maTre\":%d,\"trangThai\":\"Vắng có phép\",\"coAnBanTru\":true}".formatted(bao),
                "{\"maTre\":%d,\"trangThai\":\"Có mặt\",\"gioDen\":\"07:30\",\"coAnBanTru\":false}".formatted(vy)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Đã lưu điểm danh"))
                .andExpect(jsonPath("$.data.coMat").value(2))
                .andExpect(jsonPath("$.data.vangCoPhep").value(1))
                .andExpect(jsonPath("$.data.chuaDiemDanh").value(5))
                .andExpect(jsonPath("$.data.ds[0].gioDen", matchesPattern("\\d{2}:\\d{2}")))
                .andExpect(jsonPath("$.data.ds[0].coAnBanTru").value(true))
                .andExpect(jsonPath("$.data.ds[0].nguoiCapNhat").value("Nguyễn Thị Lan Anh"))
                .andExpect(jsonPath("$.data.ds[1].coAnBanTru").value(false))
                .andExpect(jsonPath("$.data.ds[1].gioDen").doesNotExist())
                .andExpect(jsonPath("$.data.ds[7].gioDen").value("07:30"))
                .andExpect(jsonPath("$.data.ds[7].coAnBanTru").value(false));

        // Sửa lại: cập nhật đúng dòng cũ (UNIQUE MaTre + Ngay), vắng thì xóa giờ đến
        goi("gv01", put(url), diemDanh(homNay.toString(), "{\"maTre\":%d,\"trangThai\":\"Vắng không phép\"}".formatted(anh)))
                .andExpect(jsonPath("$.data.ds[0].trangThai").value("Vắng không phép"))
                .andExpect(jsonPath("$.data.ds[0].gioDen").doesNotExist());
        entityManager.flush();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM DiemDanh WHERE NgayDiemDanh = ?", Integer.class, homNay))
                .isEqualTo(3);
        assertThat(jdbc.queryForObject("SELECT CoAnBanTru FROM DiemDanh WHERE MaTre = ? AND NgayDiemDanh = ?",
                Boolean.class, bao, homNay)).isFalse();

        goi("gv01", get("/api/giao-vien/lop"), null)
                .andExpect(jsonPath("$.data[0].coMat").value(1))
                .andExpect(jsonPath("$.data[0].vang").value(2))
                .andExpect(jsonPath("$.data[0].chuaDiemDanh").value(5));
    }

    @Test
    void ngayTuongLai_HoacQuaHanSua_400_NgayCuVanXemDuoc() throws Exception {
        String url = "/api/giao-vien/lop/" + maLop("Lá 1") + "/diem-danh";
        String muc = "{\"maTre\":%d,\"trangThai\":\"Có mặt\"}".formatted(maTre("Phạm Minh Anh"));
        goi("gv01", put(url), diemDanh(homNay.plusDays(1).toString(), muc))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("không điểm danh trước được")));
        LocalDate cu = homNay.minusDays(8);
        goi("gv01", put(url), diemDanh(cu.toString(), muc))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("7 ngày gần nhất")));
        goi("gv01", get(url).param("ngay", "2026-12-02"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.choPhepSua").value(!LocalDate.of(2026, 12, 2).isBefore(homNay.minusDays(7))))
                .andExpect(jsonPath("$.data.chuaDiemDanh").value(0)); // có dữ liệu mẫu
        goi("gv01", put(url), "{\"ngay\":\"%s\",\"ds\":[{\"maTre\":1,\"trangThai\":\"Đi muộn\"}]}".formatted(homNay))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['ds[0].trangThai']").exists());
    }

    // ------------------------------------------------------------ Trả trẻ

    @Test
    void traTre_PhaiCoMatTruoc_GioVeSauGioDen_BatBuocNguoiDon() throws Exception {
        Integer lop = maLop("Lá 1");
        Integer khang = maTre("Nguyễn Minh Khang");
        String urlTra = "/api/giao-vien/lop/%d/diem-danh/%d/tra-tre".formatted(lop, khang);
        String ngay = homNay.toString();

        goi("gv01", put(urlTra), "{\"ngay\":\"%s\",\"gioVe\":\"16:45\",\"nguoiDon\":\"Bố\"}".formatted(ngay))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("chưa được điểm danh có mặt")));

        goi("gv01", put("/api/giao-vien/lop/" + lop + "/diem-danh"),
                diemDanh(ngay, "{\"maTre\":%d,\"trangThai\":\"Có mặt\",\"gioDen\":\"07:30\"}".formatted(khang)))
                .andExpect(status().isOk());
        goi("gv01", put(urlTra), "{\"ngay\":\"%s\",\"gioVe\":\"07:00\",\"nguoiDon\":\"Bố\"}".formatted(ngay))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Giờ về phải sau giờ đến")));
        goi("gv01", put(urlTra), "{\"ngay\":\"%s\",\"gioVe\":\"16:45\"}".formatted(ngay))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.nguoiDon").value("Vui lòng nhập người đón"));
        goi("gv01", put(urlTra), "{\"ngay\":\"%s\",\"gioVe\":\"16:45\",\"nguoiDon\":\" Bà ngoại \"}".formatted(ngay))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.gioVe").value("16:45"))
                .andExpect(jsonPath("$.data.nguoiDon").value("Bà ngoại"))
                .andExpect(jsonPath("$.data.tre.hoTen").value("Nguyễn Minh Khang"));

        // Trẻ lớp khác qua URL lớp mình
        goi("gv01", put("/api/giao-vien/lop/%d/diem-danh/%d/tra-tre".formatted(lop, maTre("Phạm Đức Huy"))),
                "{\"ngay\":\"%s\",\"nguoiDon\":\"Bố\"}".formatted(ngay))
                .andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------ Bảng tháng

    @Test
    void bangThang_TongHopTheoTre_GiuLichSuTreDaChuyenLop() throws Exception {
        Integer la1 = maLop("Lá 1");
        Integer coMatLa1 = jdbc.queryForObject("""
                SELECT COUNT(*) FROM DiemDanh WHERE MaLop = ? AND TrangThai = N'Có mặt'
                AND NgayDiemDanh BETWEEN '2026-12-01' AND '2026-12-31'""", Integer.class, la1);
        MvcResult r = goi("gv01", get("/api/giao-vien/lop/" + la1 + "/diem-danh/thang").param("thang", "2026-12"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.thang").value("2026-12"))
                .andExpect(jsonPath("$.data.soNgay").value(31))
                .andExpect(jsonPath("$.data.ds.length()").value(8))
                .andReturn();
        Integer tong = JsonPath.<net.minidev.json.JSONArray>read(r.getResponse().getContentAsString(), "$.data.ds[*].soCoMat")
                .stream().mapToInt(x -> ((Number) x).intValue()).sum();
        assertThat(tong).isEqualTo(coMatLa1);

        // Chuyển 1 trẻ sang Chồi 1: vẫn nằm trong bảng tháng của Lá 1 (lịch sử), đánh dấu đã rời lớp
        entityManager.flush();
        jdbc.update("UPDATE TreEm SET MaLopHienTai = ? WHERE MaTre = ?", maLop("Chồi 1"), maTre("Vũ Anh Thư"));
        entityManager.clear();
        goi("gv01", get("/api/giao-vien/lop/" + la1 + "/diem-danh/thang").param("thang", "2026-12"), null)
                .andExpect(jsonPath("$.data.ds.length()").value(8))
                .andExpect(jsonPath("$.data.ds[7].hoTen").value("Vũ Anh Thư"))
                .andExpect(jsonPath("$.data.ds[7].conTrongLop").value(false));
        goi("gv01", get("/api/giao-vien/lop/" + la1 + "/diem-danh/thang").param("thang", "2026-13"), null)
                .andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------ Phụ huynh

    @Test
    void phuHuynh_XemConMinh_KhongXemDuocConNguoiKhac() throws Exception {
        Integer khang = maTre("Nguyễn Minh Khang");
        goi("ph01", get("/api/phu-huynh/con"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].hoTen").value("Nguyễn Minh Khang"))
                .andExpect(jsonPath("$.data[0].tenLop").value("Lá 1"))
                .andExpect(jsonPath("$.data[1].tenLop").value("Chồi 1"));
        Integer soNgay = jdbc.queryForObject("SELECT COUNT(*) FROM DiemDanh WHERE MaTre = ? AND NgayDiemDanh < '2027-01-01'"
                + " AND NgayDiemDanh >= '2026-12-01'", Integer.class, khang);
        goi("ph01", get("/api/phu-huynh/con/" + khang + "/diem-danh").param("thang", "2026-12"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(soNgay))
                .andExpect(jsonPath("$.data[0].ngay").value("2026-12-01"))
                .andExpect(jsonPath("$.data[0].nguoiCapNhat").doesNotExist());

        goi("ph02", get("/api/phu-huynh/con/" + khang + "/diem-danh"), null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Bạn chỉ xem được thông tin của con mình"));
        goi("gv01", get("/api/phu-huynh/con"), null).andExpect(status().isForbidden());
    }
}
