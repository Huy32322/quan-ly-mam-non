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
 * Ngày 7: sổ liên lạc 2 chiều + album ảnh. Dữ liệu mẫu có sổ liên lạc 07-09/12/2026 cho trẻ có mặt.
 * Ảnh lưu cục bộ (uploads/album) => xóa file đã tạo ở @AfterEach; dòng CSDL tự rollback.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SoLienLacControllerTest {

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
    private final List<String> anhDaTao = new ArrayList<>();
    private LocalDate homNay;
    private Integer lopLa1;
    private Integer khang;
    private Integer banCungLop; // 1 trẻ khác của Lá 1, không phải con ph01

    @BeforeEach
    void chuanBi() {
        homNay = LocalDate.now(clock);
        lopLa1 = jdbc.queryForObject("""
                SELECT l.MaLop FROM LopHoc l JOIN NamHoc n ON n.MaNamHoc = l.MaNamHoc
                WHERE l.TenLop = N'Lá 1' AND n.DangHienHanh = 1""", Integer.class);
        khang = jdbc.queryForObject("SELECT MaTre FROM TreEm WHERE HoTen = N'Nguyễn Minh Khang'", Integer.class);
        banCungLop = jdbc.queryForObject("""
                SELECT TOP 1 t.MaTre FROM TreEm t JOIN PhuHuynh p ON p.MaPhuHuynh = t.MaPhuHuynh
                JOIN TaiKhoan tk ON tk.MaTaiKhoan = p.MaTaiKhoan
                WHERE t.MaLopHienTai = ? AND tk.TenDangNhap <> 'ph01' AND t.TrangThaiHoc = N'Đang học'
                ORDER BY t.MaTre""", Integer.class, lopLa1);
        // Hôm nay bắt đầu sạch (máy dev có thể đã bấm thử) - rollback sau test
        jdbc.update("DELETE FROM DiemDanh WHERE MaTre IN (?, ?) AND NgayDiemDanh = ?", khang, banCungLop, homNay);
        jdbc.update("DELETE FROM SoLienLacNgay WHERE MaTre IN (?, ?) AND NgayGhiNhan = ?", khang, banCungLop, homNay);
    }

    @AfterEach
    void xoaAnh() throws Exception {
        for (String url : anhDaTao) {
            Files.deleteIfExists(Path.of("uploads", url.substring("/uploads/".length())));
        }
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

    private String urlLop() {
        return "/api/giao-vien/lop/" + lopLa1 + "/so-lien-lac";
    }

    private ResultActions ghiKhang(LocalDate ngay, String an, String nhanXet) throws Exception {
        return goi("gv01", put(urlLop()), """
                {"ngay":"%s","ds":[{"maTre":%d,"tinhTrangAn":"%s","tinhTrangNgu":"Ngủ ngon","nhanXetGiaoVien":"%s"},
                                   {"maTre":%d,"tinhTrangAn":"  ","nhanXetGiaoVien":""}]}"""
                .formatted(ngay, khang, an, nhanXet, banCungLop));
    }

    private int soThu(String tenDangNhap, String tieuDe) {
        entityManager.flush();
        return jdbc.queryForObject("""
                SELECT COUNT(*) FROM ThongBao tb JOIN TaiKhoan tk ON tk.MaTaiKhoan = tb.MaNguoiNhan
                WHERE tk.TenDangNhap = ? AND tb.TieuDe = ?""", Integer.class, tenDangNhap, tieuDe);
    }

    private ResultActions dangAnh(List<Integer> dsMaTre, MockMultipartFile... files) throws Exception {
        var req = multipart(urlLop() + "/anh").param("ngay", homNay.toString());
        dsMaTre.forEach(m -> req.param("dsMaTre", String.valueOf(m)));
        for (MockMultipartFile f : files) {
            req.file(f);
        }
        ResultActions kq = goi("gv01", req, null);
        String body = kq.andReturn().getResponse().getContentAsString();
        if (body.contains("/uploads/album/")) {
            List<String> urls = JsonPath.read(body, "$.data.ds[*].nhatKy.album[*]");
            urls.stream().distinct().filter(u -> !anhDaTao.contains(u)).forEach(anhDaTao::add);
        }
        return kq;
    }

    private static MockMultipartFile png(String ten) {
        return new MockMultipartFile("files", ten, "image/png", PNG);
    }

    // ------------------------------------------------------------ Giáo viên ghi sổ

    @Test
    void bangNgay_DuLieuMau_VaHomNayChuaGhi() throws Exception {
        goi("gv01", get(urlLop() + "?ngay=2026-12-08"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ds.length()").value(8))
                .andExpect(jsonPath("$.data.daGhi").value(greaterThan(0)))
                .andExpect(jsonPath("$.data.ds[?(@.nhatKy != null)].nhatKy.tenGiaoVien", hasItem(notNullValue())));
        goi("gv01", delete(urlLop() + "/" + khang + "/anh").param("url", "x"), null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Thiếu thông tin bắt buộc: ngay"));
        goi("gv01", get(urlLop()), null)
                .andExpect(jsonPath("$.data.duocSua").value(true))
                .andExpect(jsonPath("$.data.ds[?(@.tre.maTre == %d)].nhatKy".formatted(khang)).value(contains(nullValue())));
    }

    @Test
    void luu_BaoPhuHuynhLanDau_KhongTaoDongRong() throws Exception {
        int truoc = soThu("ph01", "Sổ liên lạc của Nguyễn Minh Khang");
        ghiKhang(homNay, "Ăn hết suất", "Bé ngoan").andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Đã lưu sổ liên lạc"))
                .andExpect(jsonPath("$.data.ds[?(@.tre.maTre == %d)].nhatKy.tinhTrangAn".formatted(khang)).value(contains("Ăn hết suất")))
                .andExpect(jsonPath("$.data.ds[?(@.tre.maTre == %d)].nhatKy".formatted(banCungLop)).value(contains(nullValue())));
        assertThat(soThu("ph01", "Sổ liên lạc của Nguyễn Minh Khang")).isEqualTo(truoc + 1);
        assertThat(jdbc.queryForObject("SELECT TOP 1 NoiDung FROM ThongBao WHERE TieuDe = N'Sổ liên lạc của Nguyễn Minh Khang' ORDER BY MaThongBao DESC",
                String.class)).contains("Ăn: Ăn hết suất").contains("Nhận xét: Bé ngoan");

        // Sửa lại trong ngày: lưu được, không báo thêm
        ghiKhang(homNay, "Ăn được một nửa", "Bé ngoan, ăn chậm").andExpect(status().isOk());
        assertThat(soThu("ph01", "Sổ liên lạc của Nguyễn Minh Khang")).isEqualTo(truoc + 1);
        assertThat(jdbc.queryForObject("SELECT TinhTrangAn FROM SoLienLacNgay WHERE MaTre = ? AND NgayGhiNhan = ?",
                String.class, khang, homNay)).isEqualTo("Ăn được một nửa");
    }

    @Test
    void luu_QuyTacNgay_TreVang_KiemTraDuLieu() throws Exception {
        ghiKhang(homNay.plusDays(1), "x", "y").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("không ghi sổ liên lạc trước được")));
        ghiKhang(homNay.minusDays(8), "x", "y").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Chỉ sửa được sổ liên lạc trong 7 ngày")));

        goi("gv01", put("/api/giao-vien/lop/" + lopLa1 + "/diem-danh"),
                "{\"ngay\":\"%s\",\"ds\":[{\"maTre\":%d,\"trangThai\":\"Vắng có phép\"}]}".formatted(homNay, khang))
                .andExpect(status().isOk());
        ghiKhang(homNay, "x", "y").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("vắng ngày")));

        goi("gv01", put(urlLop()), "{\"ngay\":\"%s\",\"ds\":[{\"maTre\":%d,\"tinhTrangAn\":\"%s\"}]}"
                .formatted(homNay, banCungLop, "a".repeat(101)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['ds[0].tinhTrangAn']").value("Tình trạng ăn tối đa 100 ký tự"));
    }

    @Test
    void chongIdor() throws Exception {
        Integer mam1 = jdbc.queryForObject("""
                SELECT l.MaLop FROM LopHoc l JOIN NamHoc n ON n.MaNamHoc = l.MaNamHoc
                WHERE l.TenLop = N'Mầm 1' AND n.DangHienHanh = 1""", Integer.class);
        goi("gv01", get("/api/giao-vien/lop/" + mam1 + "/so-lien-lac"), null).andExpect(status().isForbidden());
        goi("gv01", put("/api/giao-vien/lop/" + lopLa1 + "/so-lien-lac"),
                "{\"ngay\":\"%s\",\"ds\":[{\"maTre\":999999,\"tinhTrangAn\":\"x\"}]}".formatted(homNay))
                .andExpect(status().isBadRequest());
        goi("ph02", get("/api/phu-huynh/con/" + khang + "/so-lien-lac"), null).andExpect(status().isForbidden());
        goi("ph02", get("/api/phu-huynh/con/" + khang + "/album"), null).andExpect(status().isForbidden());
        // Sổ của trẻ khác gắn vào URL con mình => 404
        Integer soNguoiKhac = jdbc.queryForObject("SELECT TOP 1 MaNhatKy FROM SoLienLacNgay WHERE MaTre = ?",
                Integer.class, banCungLop);
        goi("ph01", put("/api/phu-huynh/con/" + khang + "/so-lien-lac/" + soNguoiKhac + "/phan-hoi"), "{\"phanHoi\":\"x\"}")
                .andExpect(status().isNotFound());
        goi("ph01", get(urlLop()), null).andExpect(status().isForbidden());
    }

    @Test
    void saiPhuongThuc_SaiKieuNoiDung_Khong500() throws Exception {
        goi("gv01", post(urlLop() + "/anh").param("ngay", homNay.toString()).param("dsMaTre", String.valueOf(khang)), null)
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.message").value("Định dạng dữ liệu gửi lên không được hỗ trợ"));
        goi("gv01", delete(urlLop()), null)
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("Thao tác không được hỗ trợ"));
    }

    // ------------------------------------------------------------ Album

    @Test
    void dangAnh_GanChoTungTre_PhuHuynhChiThayAnhCuaCon_GoAnh() throws Exception {
        int truoc = soThu("ph01", "Ảnh mới của Nguyễn Minh Khang");
        dangAnh(List.of(khang, banCungLop), png("a.png"), png("b.png"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Đã đăng 2 ảnh"))
                .andExpect(jsonPath("$.data.ds[?(@.tre.maTre == %d)].nhatKy.album.length()".formatted(khang)).value(contains(2)))
                .andExpect(jsonPath("$.data.ds[?(@.tre.maTre == %d)].nhatKy.album.length()".formatted(banCungLop)).value(contains(2)));
        assertThat(anhDaTao).hasSize(2).allMatch(u -> u.startsWith("/uploads/album/") && u.endsWith(".png"));
        assertThat(soThu("ph01", "Ảnh mới của Nguyễn Minh Khang")).isEqualTo(truoc + 1);

        goi("ph01", get("/api/phu-huynh/con/" + khang + "/album"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].url").value(anhDaTao.get(1))) // đăng sau hiện trước
                .andExpect(jsonPath("$.data[1].url").value(anhDaTao.get(0)))
                .andExpect(jsonPath("$.data[0].ngay").value(homNay.toString()));

        // Gỡ 1 ảnh khỏi album của Khang: bạn cùng ảnh vẫn giữ
        goi("gv01", delete(urlLop() + "/" + khang + "/anh").param("ngay", homNay.toString()).param("url", anhDaTao.get(0)), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ds[?(@.tre.maTre == %d)].nhatKy.album.length()".formatted(khang)).value(contains(1)))
                .andExpect(jsonPath("$.data.ds[?(@.tre.maTre == %d)].nhatKy.album.length()".formatted(banCungLop)).value(contains(2)));
        goi("gv01", delete(urlLop() + "/" + khang + "/anh").param("ngay", homNay.toString()).param("url", anhDaTao.get(0)), null)
                .andExpect(status().isNotFound());
    }

    @Test
    void dangAnh_FileKhongPhaiAnh_HoacThieuTre_KhongLuuGi() throws Exception {
        dangAnh(List.of(khang), png("a.png"), new MockMultipartFile("files", "x.png", "image/png", "<html>".getBytes()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Chỉ nhận ảnh JPG, PNG hoặc WEBP"));
        dangAnh(List.of(), png("a.png")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Vui lòng chọn ít nhất 1 trẻ có trong ảnh"));
        entityManager.flush();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM SoLienLacNgay WHERE MaTre = ? AND NgayGhiNhan = ?",
                Integer.class, khang, homNay)).isZero();
        assertThat(anhDaTao).isEmpty();
    }

    // ------------------------------------------------------------ Phụ huynh

    @Test
    void phuHuynh_XemThang_PhanHoi_BaoGiaoVien() throws Exception {
        goi("ph01", get("/api/phu-huynh/con/" + khang + "/so-lien-lac?thang=2026-12"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(greaterThan(0)))
                .andExpect(jsonPath("$.data[0].ngay").value(greaterThanOrEqualTo("2026-12-07")))
                .andExpect(jsonPath("$.data[0].tenGiaoVien").isNotEmpty());

        ghiKhang(homNay, "Ăn hết suất", "Bé ngoan").andExpect(status().isOk());
        entityManager.flush();
        Integer maNhatKy = jdbc.queryForObject("SELECT MaNhatKy FROM SoLienLacNgay WHERE MaTre = ? AND NgayGhiNhan = ?",
                Integer.class, khang, homNay);
        int truoc = soThu("gv01", "Phụ huynh Nguyễn Minh Khang phản hồi");
        String url = "/api/phu-huynh/con/" + khang + "/so-lien-lac/" + maNhatKy + "/phan-hoi";
        goi("ph01", put(url), "{\"phanHoi\":\"  Cảm ơn cô ạ  \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.phanHoiPhuHuynh").value("Cảm ơn cô ạ"));
        assertThat(soThu("gv01", "Phụ huynh Nguyễn Minh Khang phản hồi")).isEqualTo(truoc + 1);
        // Gửi lại y hệt: không báo lại
        goi("ph01", put(url), "{\"phanHoi\":\"Cảm ơn cô ạ\"}").andExpect(status().isOk());
        assertThat(soThu("gv01", "Phụ huynh Nguyễn Minh Khang phản hồi")).isEqualTo(truoc + 1);
        // Giáo viên thấy phản hồi trên màn ghi sổ
        entityManager.clear();
        goi("gv01", get(urlLop()), null)
                .andExpect(jsonPath("$.data.ds[?(@.tre.maTre == %d)].nhatKy.phanHoiPhuHuynh".formatted(khang)).value(contains("Cảm ơn cô ạ")));

        goi("ph01", put(url), "{\"phanHoi\":\"%s\"}".formatted("a".repeat(501)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.phanHoi").value("Phản hồi tối đa 500 ký tự"));
    }

    @Test
    void phuHuynh_KhongPhanHoiSoQua7Ngay() throws Exception {
        LocalDate cu = homNay.minusDays(9);
        jdbc.update("""
                INSERT INTO SoLienLacNgay (MaTre, NgayGhiNhan, NhanXetGiaoVien, MaGiaoVien)
                SELECT ?, ?, N'cũ', MaGiaoVien FROM GiaoVien g JOIN TaiKhoan t ON t.MaTaiKhoan = g.MaTaiKhoan
                WHERE t.TenDangNhap = 'gv01'""", khang, cu);
        Integer maNhatKy = jdbc.queryForObject("SELECT MaNhatKy FROM SoLienLacNgay WHERE MaTre = ? AND NgayGhiNhan = ?",
                Integer.class, khang, cu);
        goi("ph01", put("/api/phu-huynh/con/" + khang + "/so-lien-lac/" + maNhatKy + "/phan-hoi"), "{\"phanHoi\":\"x\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Chỉ phản hồi được sổ liên lạc trong 7 ngày gần nhất"));
    }
}
