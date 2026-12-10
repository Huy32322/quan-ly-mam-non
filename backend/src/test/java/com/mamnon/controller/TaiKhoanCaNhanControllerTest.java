package com.mamnon.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Ngày 12: hồ sơ cá nhân, đổi mật khẩu, quên mật khẩu bằng mã OTP email.
 * Chưa cấu hình SMTP => email ghi vào target/test-hop-thu, test đọc mã từ đó. CSDL rollback sau mỗi test;
 * mã OTP nằm trong bộ nhớ nên mỗi test dùng 1 tài khoản riêng (không vướng thời gian chờ gửi lại).
 */
@SpringBootTest(properties = {"app.upload.thu-muc=target/test-uploads", "app.email.hop-thu=target/test-hop-thu"})
@AutoConfigureMockMvc
@Transactional
class TaiKhoanCaNhanControllerTest {

    private static final Path HOP_THU = Path.of("target/test-hop-thu");
    private static final Pattern MA = Pattern.compile("Subject: .*?(\\d{6})");
    private static final byte[] PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==");

    @Autowired
    private MockMvc mvc;

    private String dangNhap(String dinhDanh, String matKhau) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"dinhDanh\":\"%s\",\"matKhau\":\"%s\"}".formatted(dinhDanh, matKhau))).andReturn();
        assertThat(r.getResponse().getStatus()).as("đăng nhập %s", dinhDanh).isEqualTo(200);
        return JsonPath.read(r.getResponse().getContentAsString(), "$.data.accessToken");
    }

    private ResultActions json(String token, org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req,
                               String body) throws Exception {
        if (token != null) {
            req.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(req.contentType(MediaType.APPLICATION_JSON).content(body == null ? "" : body));
    }

    /** Email gửi tới `den` (chờ tối đa 5 giây vì gửi bất đồng bộ), mới nhất trước. */
    private List<String> thuGuiToi(String den, int itNhat) throws Exception {
        long het = System.currentTimeMillis() + 5000;
        while (true) {
            List<String> ds = docHopThu(den);
            if (ds.size() >= itNhat || System.currentTimeMillis() > het) {
                return ds;
            }
            Thread.sleep(100);
        }
    }

    private static List<String> docHopThu(String den) throws IOException {
        if (!Files.isDirectory(HOP_THU)) {
            return List.of();
        }
        try (Stream<Path> s = Files.list(HOP_THU)) {
            return s.sorted(Comparator.comparing(Path::getFileName).reversed())
                    .map(p -> {
                        try {
                            return Files.readString(p, StandardCharsets.UTF_8);
                        } catch (IOException e) {
                            throw new IllegalStateException(e);
                        }
                    })
                    .filter(t -> t.contains("\nTo: " + den + "\n"))
                    .toList();
        }
    }

    private static String maTrong(String thu) {
        Matcher m = MA.matcher(thu);
        assertThat(m.find()).as("email có mã OTP").isTrue();
        return m.group(1);
    }

    @Test
    void hoSo_xemSuaEmailDiaChi_doiAnh() throws Exception {
        String ph = dangNhap("ph01", "123456");
        mvc.perform(get("/api/tai-khoan/toi").header("Authorization", "Bearer " + ph))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tenDangNhap").value("ph01"))
                .andExpect(jsonPath("$.data.vaiTro").value("PhuHuynh"))
                .andExpect(jsonPath("$.data.diaChi").isNotEmpty())
                .andExpect(jsonPath("$.data.chuyenMon").doesNotExist());

        json(ph, put("/api/tai-khoan/toi"), "{\"email\":\" PH01.Moi@Example.com \",\"diaChi\":\"12 Hoa Sứ\",\"ngheNghiep\":\"\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("ph01.moi@example.com"))
                .andExpect(jsonPath("$.data.diaChi").value("12 Hoa Sứ"))
                .andExpect(jsonPath("$.data.ngheNghiep").doesNotExist());
        json(ph, put("/api/tai-khoan/toi"), "{\"email\":\"gv01@mamnon.test\"}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errors.email").exists());
        json(ph, put("/api/tai-khoan/toi"), "{\"email\":\"khong-phai-email\",\"diaChi\":\" \"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.email").exists());
        json(ph, put("/api/tai-khoan/toi"), "{\"diaChi\":\" \"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.diaChi").exists());

        mvc.perform(multipart("/api/tai-khoan/toi/anh-dai-dien")
                        .file(new MockMultipartFile("anh", "a.png", "image/png", PNG))
                        .header("Authorization", "Bearer " + ph))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.anhDaiDien", startsWith("/uploads/anh-dai-dien/")));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + ph))
                .andExpect(jsonPath("$.data.anhDaiDien", startsWith("/uploads/anh-dai-dien/")));

        String gv = dangNhap("gv01", "123456");
        mvc.perform(get("/api/tai-khoan/toi").header("Authorization", "Bearer " + gv))
                .andExpect(jsonPath("$.data.chuyenMon").isNotEmpty())
                .andExpect(jsonPath("$.data.diaChi").doesNotExist());
        mvc.perform(get("/api/tai-khoan/toi")).andExpect(status().isUnauthorized());
    }

    @Test
    void doiMatKhau_kiemTraMatKhauCu_capPhienMoi() throws Exception {
        String gv = dangNhap("gv03", "123456");
        json(gv, post("/api/auth/doi-mat-khau"), "{\"matKhauCu\":\"sai\",\"matKhauMoi\":\"MoiMoi@1\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.matKhauCu").value("Mật khẩu hiện tại không đúng"));
        json(gv, post("/api/auth/doi-mat-khau"), "{\"matKhauCu\":\"123456\",\"matKhauMoi\":\"123456\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.matKhauMoi").exists());
        json(gv, post("/api/auth/doi-mat-khau"), "{\"matKhauCu\":\"123456\",\"matKhauMoi\":\"123\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.matKhauMoi").value("Mật khẩu mới từ 6 đến 72 ký tự"));
        json(null, post("/api/auth/doi-mat-khau"), "{\"matKhauCu\":\"123456\",\"matKhauMoi\":\"MoiMoi@1\"}")
                .andExpect(status().isUnauthorized());

        json(gv, post("/api/auth/doi-mat-khau"), "{\"matKhauCu\":\"123456\",\"matKhauMoi\":\"MoiMoi@1\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(header().string("Set-Cookie", containsString("refresh_token=")));
        dangNhap("gv03", "MoiMoi@1");
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"dinhDanh\":\"gv03\",\"matKhau\":\"123456\"}")).andExpect(status().isUnauthorized());
    }

    @Test
    void quenMatKhau_maOtpQuaEmail_dungMotLan() throws Exception {
        String chung = "Nếu thông tin đúng và tài khoản đã đăng ký email";
        // Không lộ tài khoản: tài khoản không tồn tại trả lời y hệt
        json(null, post("/api/auth/quen-mat-khau"), "{\"dinhDanh\":\"khongtontai\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.message", startsWith(chung)));
        json(null, post("/api/auth/quen-mat-khau"), "{\"dinhDanh\":\"\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.dinhDanh").exists());

        int truoc = docHopThu("gv02@mamnon.test").size();
        json(null, post("/api/auth/quen-mat-khau"), "{\"dinhDanh\":\"gv02\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.message", startsWith(chung)));
        List<String> thu = thuGuiToi("gv02@mamnon.test", truoc + 1);
        assertThat(thu).hasSize(truoc + 1);
        assertThat(thu.getFirst()).contains("tài khoản \"gv02\"").contains("10 phút");
        String ma = maTrong(thu.getFirst());

        // Gửi lại ngay (chưa đủ 60 giây): không tạo mã mới, không gửi thêm email
        json(null, post("/api/auth/quen-mat-khau"), "{\"dinhDanh\":\"gv02@mamnon.test\"}").andExpect(status().isOk());
        Thread.sleep(300);
        assertThat(docHopThu("gv02@mamnon.test")).hasSize(truoc + 1);

        String sai = ma.equals("000000") ? "111111" : "000000";
        json(null, post("/api/auth/dat-lai-mat-khau"), "{\"dinhDanh\":\"gv02\",\"maOtp\":\"%s\",\"matKhauMoi\":\"QuenRoi@1\"}".formatted(sai))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.maOtp").value("Mã xác nhận không đúng hoặc đã hết hạn"));
        json(null, post("/api/auth/dat-lai-mat-khau"), "{\"dinhDanh\":\"gv02\",\"maOtp\":\"12ab\",\"matKhauMoi\":\"1\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.maOtp").exists()).andExpect(jsonPath("$.errors.matKhauMoi").exists());

        json(null, post("/api/auth/dat-lai-mat-khau"), "{\"dinhDanh\":\"0987000002\",\"maOtp\":\"%s\",\"matKhauMoi\":\"QuenRoi@1\"}".formatted(ma))
                .andExpect(status().isOk());
        dangNhap("gv02", "QuenRoi@1");
        // Mã chỉ dùng 1 lần
        json(null, post("/api/auth/dat-lai-mat-khau"), "{\"dinhDanh\":\"gv02\",\"maOtp\":\"%s\",\"matKhauMoi\":\"LanHai@22\"}".formatted(ma))
                .andExpect(status().isBadRequest());
    }

    @Test
    void quenMatKhau_sai5LanThiHuyMa() throws Exception {
        int truoc = docHopThu("gv04@mamnon.test").size();
        json(null, post("/api/auth/quen-mat-khau"), "{\"dinhDanh\":\"gv04\"}").andExpect(status().isOk());
        String ma = maTrong(thuGuiToi("gv04@mamnon.test", truoc + 1).getFirst());
        String sai = ma.equals("000000") ? "111111" : "000000";
        for (int i = 0; i < 5; i++) {
            json(null, post("/api/auth/dat-lai-mat-khau"), "{\"dinhDanh\":\"gv04\",\"maOtp\":\"%s\",\"matKhauMoi\":\"QuenRoi@1\"}".formatted(sai))
                    .andExpect(status().isBadRequest());
        }
        json(null, post("/api/auth/dat-lai-mat-khau"), "{\"dinhDanh\":\"gv04\",\"maOtp\":\"%s\",\"matKhauMoi\":\"QuenRoi@1\"}".formatted(ma))
                .andExpect(status().isBadRequest());
        dangNhap("gv04", "123456");
    }
}
