package com.mamnon.storage;

import com.mamnon.common.exception.AppException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Ngày 4: kiểm tra ảnh tải lên + 2 cách lưu (Cloudinary giả lập bằng MockRestServiceServer, thư mục tạm). */
class LuuTruAnhTest {

    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13};
    static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16};

    // ------------------------------------------------------------ AnhHopLe

    @Test
    void nhanDienTheoNoiDung_KhongTinTenFile() {
        assertThat(AnhHopLe.tuDuLieu(PNG).duoi()).isEqualTo("png");
        assertThat(AnhHopLe.tuDuLieu(JPG).duoi()).isEqualTo("jpg");
        assertThat(AnhHopLe.tuDuLieu("RIFF\0\0\0\0WEBPVP8 ".getBytes()).duoi()).isEqualTo("webp");
        // File HTML/script đổi đuôi thành .png vẫn bị chặn vì nội dung không phải ảnh
        assertThatThrownBy(() -> AnhHopLe.tuDuLieu("<script>alert(1)</script>".getBytes()))
                .isInstanceOf(AppException.class).hasMessageContaining("JPG, PNG hoặc WEBP");
        assertThatThrownBy(() -> AnhHopLe.tuDuLieu("GIF89a".getBytes())).isInstanceOf(AppException.class);
    }

    // ------------------------------------------------------------ Cloudinary

    @Test
    void chuKyCloudinary_KhopViDuTrongTaiLieu() {
        // Ví dụ trong tài liệu "Generating authentication signatures" của Cloudinary
        TreeMap<String, String> thamSo = new TreeMap<>();
        thamSo.put("timestamp", "1315060510");
        thamSo.put("public_id", "sample_image");
        thamSo.put("eager", "w_400,h_300,c_pad|w_260,h_200,c_crop");
        assertThat(CloudinaryLuuTruAnh.kyTen(thamSo, "abcd")).isEqualTo("bfd09f95f331f558cbd1320e67aa8d488770583e");
    }

    private static final UploadProperties.Cloudinary CAU_HINH =
            new UploadProperties.Cloudinary("demo", "123456789", "bi-mat", "mamnon");
    private static final Clock DONG_HO = Clock.fixed(Instant.ofEpochSecond(1_800_000_000L), ZoneOffset.UTC);

    @Test
    void taiLenCloudinary_GuiDuThamSoKy_TraVeSecureUrl() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://api.cloudinary.com/v1_1/demo/image/upload"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("name=\"api_key\"")))
                .andExpect(content().string(containsString("123456789")))
                .andExpect(content().string(containsString("1800000000")))
                .andExpect(content().string(containsString("mamnon/tre-em")))
                .andExpect(content().string(containsString("name=\"signature\"")))
                .andRespond(withSuccess("{\"secure_url\":\"https://res.cloudinary.com/demo/image/upload/v1/mamnon/tre-em/x.png\"}",
                        MediaType.APPLICATION_JSON));

        String url = new CloudinaryLuuTruAnh(CAU_HINH, builder, DONG_HO).luu(AnhHopLe.tuDuLieu(PNG), "tre-em");

        assertThat(url).isEqualTo("https://res.cloudinary.com/demo/image/upload/v1/mamnon/tre-em/x.png");
        server.verify();
    }

    @Test
    void cloudinaryBaoLoi_TraLoi502TiengViet_KhongLoApiSecret() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://api.cloudinary.com/v1_1/demo/image/upload"))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("bi-mat"))))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("{\"error\":{\"message\":\"Invalid Signature\"}}")
                        .contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> new CloudinaryLuuTruAnh(CAU_HINH, builder, DONG_HO).luu(AnhHopLe.tuDuLieu(PNG), "tre-em"))
                .isInstanceOfSatisfying(AppException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
                    assertThat(e.getMessage()).contains("Không tải được ảnh");
                });
        server.verify();
    }

    // ------------------------------------------------------------ Lưu cục bộ

    @Test
    void luuCucBo_TenFileNgauNhien_DungDuoi(@TempDir Path tam) throws Exception {
        LocalLuuTruAnh local = new LocalLuuTruAnh(tam);
        String url1 = local.luu(AnhHopLe.tuDuLieu(PNG), "tre-em");
        String url2 = local.luu(AnhHopLe.tuDuLieu(PNG), "tre-em");

        assertThat(url1).startsWith("/uploads/tre-em/").endsWith(".png").isNotEqualTo(url2);
        Path file = tam.resolve(url1.substring("/uploads/".length()));
        assertThat(Files.readAllBytes(file)).isEqualTo(PNG);
        // Không cho thư mục kiểu ../ thoát ra ngoài thư mục gốc
        assertThatThrownBy(() -> local.luu(AnhHopLe.tuDuLieu(PNG), "../ngoai")).isInstanceOf(IllegalArgumentException.class);
    }
}
