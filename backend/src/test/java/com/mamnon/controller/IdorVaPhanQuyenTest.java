package com.mamnon.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.net.URI;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Ngày 14: kiểm thử IDOR và phân quyền theo vai trò trên TOÀN BỘ API, không liệt kê tay.
 * <p>
 * Các route được dò từ {@link RequestMappingHandlerMapping}: route mới thêm sau này tự động bị kiểm tra.
 * Nếu route mới có biến đường dẫn / @RequestBody mà test chưa biết điền thế nào, test FAIL và chỉ ra chỗ cần bổ sung
 * (không lặng lẽ bỏ qua).
 * <ul>
 *   <li>Giáo viên gv01 (Lá 1 + Chồi 1) gọi mọi route {@code /api/giao-vien/lop/{maLop}/...} với lớp Mầm 1 -> 403.</li>
 *   <li>Phụ huynh ph01 gọi mọi route {@code /api/phu-huynh/con/{maTre}/...} với con của ph05 -> 403.</li>
 *   <li>ID lồng nhau: lớp / con của mình nhưng trẻ, đơn, hóa đơn, nhật ký của người khác -> 4xx và dữ liệu không đổi.</li>
 *   <li>Ma trận vai trò: mọi route admin với gv / ph -> 403, không token -> 401; route gv với ph và ngược lại -> 403.</li>
 * </ul>
 * Dữ liệu "của người khác" do test tự chèn, rollback sau mỗi test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class IdorVaPhanQuyenTest {

    private static final Pattern BIEN = Pattern.compile("\\{(\\w+)}");
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D, 'I', 'H', 'D', 'R'};

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private Clock clock;
    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping mapping;

    private final Map<String, String> token = new HashMap<>();
    private LocalDate homNay;

    // Của mình
    private int lopLa1;
    private int treKhang;        // con ph01, lớp Lá 1
    // Của người khác
    private int lopMam1;         // gv01 không phụ trách
    private int treMam;          // trẻ lớp Mầm 1 (HS2026017)
    private int treHung;         // con ph05, lớp Lá 1 (HS2026005)
    private int donNghiMam, donThuocMam;
    private int donNghiHung, donThuocHung, nhatKyHung, hoaDonHung, hoaDonHungDaTra, thongBaoPh05;

    @BeforeEach
    void chuanBi() {
        homNay = LocalDate.now(clock);
        lopLa1 = maLop("Lá 1");
        lopMam1 = maLop("Mầm 1");
        treKhang = maTre("HS2026001");
        treHung = maTre("HS2026005");
        treMam = maTre("HS2026017");

        donNghiMam = donNghi(treMam);
        donThuocMam = donThuoc(treMam);
        donNghiHung = donNghi(treHung);
        donThuocHung = donThuoc(treHung);
        nhatKyHung = jdbc.queryForObject("""
                INSERT INTO SoLienLacNgay (MaTre, NgayGhiNhan, NhanXetGiaoVien, MaGiaoVien) OUTPUT INSERTED.MaNhatKy
                SELECT ?, '2099-01-05', N'E2E IDOR', MIN(MaGiaoVien) FROM GiaoVien""", Integer.class, treHung);
        hoaDonHung = hoaDon(treHung, 1, false);
        hoaDonHungDaTra = hoaDon(treHung, 2, true);
        thongBaoPh05 = jdbc.queryForObject("""
                INSERT INTO ThongBao (TieuDe, NoiDung, LoaiThongBao, MaNguoiNhan) OUTPUT INSERTED.MaThongBao
                SELECT N'E2E IDOR', N'riêng ph05', 'NoiBo', MaTaiKhoan FROM TaiKhoan WHERE TenDangNhap = 'ph05'""",
                Integer.class);
    }

    // ------------------------------------------------------------------ 1. Route của người khác: luôn 403

    @Test
    void giaoVien_MoiRouteTheoLop_LopKhongPhuTrach_403() throws Exception {
        Map<String, Integer> bien = Map.of("maLop", lopMam1, "maTre", treMam,
                "maDonNghi", donNghiMam, "maDonThuoc", donThuocMam);
        List<Route> ds = dsRoute("/api/giao-vien/lop/{maLop}");
        assertThat(ds).as("số route giáo viên theo lớp").hasSizeGreaterThanOrEqualTo(15);
        kiemTatCa("gv01", ds, bien, treMam, 403);
    }

    @Test
    void phuHuynh_MoiRouteTheoCon_ConNguoiKhac_403() throws Exception {
        Map<String, Integer> bien = Map.of("maTre", treHung, "maDonNghi", donNghiHung, "maDonThuoc", donThuocHung,
                "maNhatKy", nhatKyHung, "maHoaDon", hoaDonHung);
        List<Route> ds = dsRoute("/api/phu-huynh/con/{maTre}");
        assertThat(ds).as("số route phụ huynh theo con").hasSizeGreaterThanOrEqualTo(15);
        kiemTatCa("ph01", ds, bien, treHung, 403);
    }

    // ------------------------------------------------------------------ 2. ID lồng nhau: cha của mình, con của người khác

    @Test
    void giaoVien_LopCuaMinh_NhungTreVaDonLopKhac_BiChan_KhongGhiGi() throws Exception {
        String lop = "/api/giao-vien/lop/" + lopLa1;
        long ddTruoc = dem("SELECT COUNT(*) FROM DiemDanh WHERE MaTre = ?", treMam);
        long sllTruoc = dem("SELECT COUNT(*) FROM SoLienLacNgay WHERE MaTre = ?", treMam);
        long skTruoc = dem("SELECT COUNT(*) FROM SucKhoeDinhKy WHERE MaTre = ?", treMam);

        bichan("gv01", json(HttpMethod.PUT, lop + "/diem-danh",
                "{\"ngay\":\"%s\",\"ds\":[{\"maTre\":%d,\"trangThai\":\"Có mặt\",\"coAnBanTru\":true}]}".formatted(homNay, treMam)));
        bichan("gv01", json(HttpMethod.PUT, lop + "/diem-danh/" + treMam + "/tra-tre",
                "{\"ngay\":\"%s\",\"nguoiDon\":\"E2E\"}".formatted(homNay)));
        bichan("gv01", json(HttpMethod.PUT, lop + "/so-lien-lac",
                "{\"ngay\":\"%s\",\"ds\":[{\"maTre\":%d,\"nhanXetGiaoVien\":\"E2E\"}]}".formatted(homNay, treMam)));
        bichan("gv01", multipart(HttpMethod.POST, URI.create(lop + "/so-lien-lac/anh?ngay=" + homNay + "&dsMaTre=" + treMam))
                .file(new MockMultipartFile("files", "a.png", "image/png", PNG)));
        bichan("gv01", request(HttpMethod.DELETE, URI.create(lop + "/so-lien-lac/" + treMam + "/anh?ngay=" + homNay
                + "&url=/uploads/a.png")));
        bichan("gv01", json(HttpMethod.PUT, lop + "/suc-khoe",
                "{\"ngay\":\"%s\",\"ds\":[{\"maTre\":%d,\"chieuCaoCm\":100,\"canNangKg\":16}]}".formatted(homNay, treMam)));
        bichan("gv01", request(HttpMethod.DELETE, URI.create(lop + "/suc-khoe/" + treMam + "?ngay=2026-11-16")));
        bichan("gv01", json(HttpMethod.PATCH, lop + "/don-nghi/" + donNghiMam, "{\"trangThai\":\"Đã xác nhận\"}"));
        bichan("gv01", request(HttpMethod.PATCH, URI.create(lop + "/don-thuoc/" + donThuocMam + "/da-cho-uong")));

        assertThat(dem("SELECT COUNT(*) FROM DiemDanh WHERE MaTre = ?", treMam)).isEqualTo(ddTruoc);
        assertThat(dem("SELECT COUNT(*) FROM SoLienLacNgay WHERE MaTre = ?", treMam)).isEqualTo(sllTruoc);
        assertThat(dem("SELECT COUNT(*) FROM SucKhoeDinhKy WHERE MaTre = ?", treMam)).isEqualTo(skTruoc);
        assertThat(chuoi("SELECT TrangThaiDuyet FROM DonXinNghi WHERE MaDonNghi = ?", donNghiMam)).isEqualTo("Chờ duyệt");
        assertThat(chuoi("SELECT TrangThaiUong FROM DonDanThuoc WHERE MaDonThuoc = ?", donThuocMam)).isEqualTo("Chưa uống");
    }

    @Test
    void phuHuynh_ConCuaMinh_NhungDonHoaDonNhatKyCuaConNguoiKhac_BiChan_KhongGhiGi() throws Exception {
        String con = "/api/phu-huynh/con/" + treKhang;

        bichan("ph01", request(HttpMethod.GET, URI.create(con + "/hoa-don/" + hoaDonHung + "/thanh-toan")));
        bichan("ph01", multipart(HttpMethod.POST, URI.create(con + "/hoa-don/" + hoaDonHung + "/bien-lai"))
                .file(new MockMultipartFile("anh", "a.png", "image/png", PNG)));
        bichan("ph01", request(HttpMethod.GET, URI.create(con + "/hoa-don/" + hoaDonHungDaTra + "/bien-lai.pdf")));
        bichan("ph01", json(HttpMethod.PUT, con + "/so-lien-lac/" + nhatKyHung + "/phan-hoi", "{\"phanHoi\":\"E2E\"}"));
        bichan("ph01", request(HttpMethod.DELETE, URI.create(con + "/don-nghi/" + donNghiHung)));
        bichan("ph01", request(HttpMethod.DELETE, URI.create(con + "/don-thuoc/" + donThuocHung)));
        bichan("ph01", request(HttpMethod.PATCH, URI.create("/api/thong-bao/" + thongBaoPh05 + "/da-doc")));

        assertThat(dem("SELECT COUNT(*) FROM GiaoDichThanhToan WHERE MaHoaDon = ?", hoaDonHung)).isZero();
        assertThat(chuoi("SELECT TrangThaiThanhToan FROM HoaDonHocPhi WHERE MaHoaDon = ?", hoaDonHung))
                .isEqualTo("Chưa thanh toán");
        assertThat(chuoi("SELECT PhanHoiPhuHuynh FROM SoLienLacNgay WHERE MaNhatKy = ?", nhatKyHung)).isNull();
        assertThat(dem("SELECT COUNT(*) FROM DonXinNghi WHERE MaDonNghi = ?", donNghiHung)).isOne();
        assertThat(dem("SELECT COUNT(*) FROM DonDanThuoc WHERE MaDonThuoc = ?", donThuocHung)).isOne();
        assertThat(dem("SELECT COUNT(*) FROM ThongBao WHERE MaThongBao = ? AND DaDoc = 1", thongBaoPh05)).isZero();
    }

    // ------------------------------------------------------------------ 3. Ma trận vai trò theo tiền tố URL

    @Test
    void maTranVaiTro_TheoTienToUrl() throws Exception {
        List<Route> admin = dsRoute("/api/admin/");
        List<Route> gv = dsRoute("/api/giao-vien/");
        List<Route> ph = dsRoute("/api/phu-huynh/");
        assertThat(admin).hasSizeGreaterThanOrEqualTo(40);

        List<String> sai = new ArrayList<>();
        for (Route r : admin) {
            kiemVaiTro(sai, r, "gv01", 403);
            kiemVaiTro(sai, r, "ph01", 403);
            kiemVaiTro(sai, r, null, 401);
        }
        for (Route r : gv) {
            kiemVaiTro(sai, r, "ph01", 403);
            kiemVaiTro(sai, r, "admin", 403);
            kiemVaiTro(sai, r, null, 401);
        }
        for (Route r : ph) {
            kiemVaiTro(sai, r, "gv01", 403);
            kiemVaiTro(sai, r, "admin", 403);
            kiemVaiTro(sai, r, null, 401);
        }
        assertThat(sai).as("route trả sai mã khi gọi bằng vai trò khác").isEmpty();
    }

    // ------------------------------------------------------------------ Dò route

    private record Route(RequestMethod method, String mau, HandlerMethod handler, boolean laMultipart) {
        @Override
        public String toString() {
            return method + " " + mau;
        }
    }

    private List<Route> dsRoute(String tienTo) {
        Map<String, Route> kq = new TreeMap<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> e : mapping.getHandlerMethods().entrySet()) {
            RequestMappingInfo info = e.getKey();
            boolean multipart = info.getConsumesCondition().getConsumableMediaTypes().stream()
                    .anyMatch(MediaType.MULTIPART_FORM_DATA::includes);
            for (String mau : info.getPatternValues()) {
                if (!mau.startsWith(tienTo)) {
                    continue;
                }
                for (RequestMethod m : info.getMethodsCondition().getMethods()) {
                    Route r = new Route(m, mau, e.getValue(), multipart);
                    kq.put(r.toString(), r);
                }
            }
        }
        return new ArrayList<>(kq.values());
    }

    /** Gọi từng route bằng ID của người khác, gom mọi route trả sai mã rồi báo một lần. */
    private void kiemTatCa(String ai, List<Route> ds, Map<String, Integer> bien, int maTreKhac, int mongDoi) throws Exception {
        List<String> sai = new ArrayList<>();
        for (Route r : ds) {
            String url = dien(r.mau(), bien) + "?ngay=" + homNay + "&thang=" + homNay.toString().substring(0, 7)
                    + "&url=/uploads/a.png&dsMaTre=" + maTreKhac;
            int ma = goi(ai, taoYeuCau(r, url, maTreKhac)).getResponse().getStatus();
            if (ma != mongDoi) {
                sai.add(r + " -> " + ma);
            }
        }
        assertThat(sai).as("route trả sai mã khi dùng ID của người khác (mong đợi %d)", mongDoi).isEmpty();
    }

    private void kiemVaiTro(List<String> sai, Route r, String ai, int mongDoi) throws Exception {
        String url = r.mau().replaceAll("\\{\\w+}", "1");
        AbstractMockHttpServletRequestBuilder<?> y = request(HttpMethod.valueOf(r.method().name()), URI.create(url));
        int ma = (ai == null ? mvc.perform(y).andReturn() : goi(ai, y)).getResponse().getStatus();
        if (ma != mongDoi) {
            sai.add("%s [%s] -> %d (mong đợi %d)".formatted(r, ai == null ? "không token" : ai, ma, mongDoi));
        }
    }

    private static String dien(String mau, Map<String, Integer> bien) {
        Matcher m = BIEN.matcher(mau);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            Integer v = bien.get(m.group(1));
            assertThat(v).as("Route %s có biến {%s}: thêm giá trị ID của người khác cho biến này vào test", mau, m.group(1))
                    .isNotNull();
            m.appendReplacement(sb, String.valueOf(v));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /** Body hợp lệ về mặt định dạng (để lỗi 400 do validate không che mất kiểm tra quyền). */
    private AbstractMockHttpServletRequestBuilder<?> taoYeuCau(Route r, String url, int maTreKhac) {
        HttpMethod m = HttpMethod.valueOf(r.method().name());
        if (r.laMultipart()) {
            MockMultipartHttpServletRequestBuilder b = multipart(m, URI.create(url));
            for (MethodParameter p : r.handler().getMethodParameters()) {
                RequestPart part = p.getParameterAnnotation(RequestPart.class);
                if (part != null) {
                    String ten = part.value().isEmpty() ? part.name() : part.value();
                    b.file(new MockMultipartFile(ten, "a.png", "image/png", PNG));
                }
            }
            return b;
        }
        boolean coBody = Arrays.stream(r.handler().getMethodParameters())
                .anyMatch(p -> p.hasParameterAnnotation(RequestBody.class));
        if (!coBody) {
            return request(m, URI.create(url));
        }
        String body = switch (r.handler().getMethod().getName() + " " + r.mau().substring(r.mau().lastIndexOf('/'))) {
            case "luu /diem-danh" -> "{\"ngay\":\"%s\",\"ds\":[{\"maTre\":%d,\"trangThai\":\"Có mặt\"}]}".formatted(homNay, maTreKhac);
            case "traTre /tra-tre" -> "{\"ngay\":\"%s\",\"nguoiDon\":\"E2E\"}".formatted(homNay);
            case "luu /so-lien-lac" -> "{\"ngay\":\"%s\",\"ds\":[{\"maTre\":%d,\"nhanXetGiaoVien\":\"E2E\"}]}".formatted(homNay, maTreKhac);
            case "luu /suc-khoe" -> "{\"ngay\":\"%s\",\"ds\":[{\"maTre\":%d,\"chieuCaoCm\":100,\"canNangKg\":16}]}".formatted(homNay, maTreKhac);
            case "xuLyDonNghi /{maDonNghi}" -> "{\"trangThai\":\"Đã xác nhận\"}";
            case "phanHoi /phan-hoi" -> "{\"phanHoi\":\"E2E\"}";
            case "taoDonNghi /don-nghi" -> "{\"tuNgay\":\"%s\",\"denNgay\":\"%s\",\"lyDo\":\"E2E\"}".formatted(homNay, homNay);
            default -> throw new AssertionError("Route " + r + " nhận @RequestBody: thêm body mẫu hợp lệ vào taoYeuCau()");
        };
        return request(m, URI.create(url)).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    // ------------------------------------------------------------------ Gọi API

    private String tk(String ai) throws Exception {
        if (!token.containsKey(ai)) {
            MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"dinhDanh\":\"%s\",\"matKhau\":\"123456\"}".formatted(ai))).andReturn();
            token.put(ai, JsonPath.read(r.getResponse().getContentAsString(), "$.data.accessToken"));
        }
        return token.get(ai);
    }

    private MvcResult goi(String ai, AbstractMockHttpServletRequestBuilder<?> y) throws Exception {
        return mvc.perform(y.header("Authorization", "Bearer " + tk(ai))).andReturn();
    }

    private static AbstractMockHttpServletRequestBuilder<?> json(HttpMethod m, String url, String body) {
        return request(m, URI.create(url)).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    /** Bị chặn = 4xx và body báo lỗi (403 hoặc 404 đều được: không lộ dữ liệu, không ghi). */
    private void bichan(String ai, AbstractMockHttpServletRequestBuilder<?> y) throws Exception {
        MvcResult r = goi(ai, y);
        int ma = r.getResponse().getStatus();
        assertThat(ma).as("%s %s", r.getRequest().getMethod(), r.getRequest().getRequestURI()).isIn(400, 403, 404, 409);
        assertThat(r.getResponse().getContentAsString()).contains("\"success\":false");
    }

    // ------------------------------------------------------------------ Dữ liệu

    private int maLop(String ten) {
        return jdbc.queryForObject("""
                SELECT l.MaLop FROM LopHoc l JOIN NamHoc n ON n.MaNamHoc = l.MaNamHoc
                WHERE l.TenLop = ? AND n.DangHienHanh = 1""", Integer.class, ten);
    }

    private int maTre(String maHs) {
        return jdbc.queryForObject("SELECT MaTre FROM TreEm WHERE MaHocSinh = ?", Integer.class, maHs);
    }

    private int donNghi(int tre) {
        return jdbc.queryForObject("""
                INSERT INTO DonXinNghi (MaTre, MaPhuHuynh, TuNgay, DenNgay, LyDo) OUTPUT INSERTED.MaDonNghi
                SELECT MaTre, MaPhuHuynh, ?, ?, N'E2E IDOR' FROM TreEm WHERE MaTre = ?""",
                Integer.class, homNay.plusDays(30), homNay.plusDays(30), tre);
    }

    private int donThuoc(int tre) {
        return jdbc.queryForObject("""
                INSERT INTO DonDanThuoc (MaTre, MaPhuHuynh, NgayApDung, ChiTietThuoc) OUTPUT INSERTED.MaDonThuoc
                SELECT MaTre, MaPhuHuynh, ?, N'E2E IDOR' FROM TreEm WHERE MaTre = ?""", Integer.class, homNay, tre);
    }

    private int hoaDon(int tre, int thang, boolean daTra) {
        return jdbc.queryForObject("""
                INSERT INTO HoaDonHocPhi (MaTre, MaLop, Thang, Nam, TongTien, TrangThaiThanhToan, HanThanhToan, NgayThanhToan)
                OUTPUT INSERTED.MaHoaDon
                SELECT MaTre, MaLopHienTai, ?, 2099, 1000000, ?, '2099-12-31', ? FROM TreEm WHERE MaTre = ?""",
                Integer.class, thang, daTra ? "Đã thanh toán" : "Chưa thanh toán",
                daTra ? Timestamp.valueOf("2099-01-02 08:00:00") : null, tre);
    }

    private long dem(String sql, Object... thamSo) {
        return jdbc.queryForObject(sql, Long.class, thamSo);
    }

    private String chuoi(String sql, Object... thamSo) {
        return jdbc.queryForObject(sql, String.class, thamSo);
    }
}
