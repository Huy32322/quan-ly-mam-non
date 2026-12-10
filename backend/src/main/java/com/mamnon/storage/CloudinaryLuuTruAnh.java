package com.mamnon.storage;

import com.mamnon.common.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Tải ảnh lên Cloudinary qua REST API (signed upload), không dùng SDK.
 * Chữ ký = SHA-1( các tham số (trừ file, api_key) sắp xếp theo tên, nối "k=v" bằng "&", + api_secret ).
 * api_secret chỉ nằm ở backend, không bao giờ gửi xuống trình duyệt.
 */
@Slf4j
public class CloudinaryLuuTruAnh implements LuuTruAnh {

    static final String API = "https://api.cloudinary.com/v1_1/";

    private final UploadProperties.Cloudinary cauHinh;
    private final RestClient restClient;
    private final Clock clock;

    public CloudinaryLuuTruAnh(UploadProperties.Cloudinary cauHinh, RestClient.Builder builder, Clock clock) {
        this.cauHinh = cauHinh;
        this.restClient = builder.baseUrl(API + cauHinh.cloudName()).build();
        this.clock = clock;
        log.info("Ảnh được lưu trên Cloudinary (cloud: {})", cauHinh.cloudName());
    }

    @Override
    public String luu(AnhHopLe anh, String thuMuc) {
        SortedMap<String, String> thamSo = new TreeMap<>();
        thamSo.put("folder", cauHinh.thuMucGoc() + "/" + thuMuc);
        thamSo.put("public_id", UUID.randomUUID().toString());
        thamSo.put("timestamp", String.valueOf(clock.instant().getEpochSecond()));

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        thamSo.forEach(body::add);
        body.add("api_key", cauHinh.apiKey());
        body.add("signature", kyTen(thamSo, cauHinh.apiSecret()));
        body.add("file", new ByteArrayResource(anh.duLieu()) {
            @Override
            public String getFilename() {
                return "anh." + anh.duoi();
            }
        });

        try {
            Map<?, ?> kq = restClient.post().uri("/image/upload")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            Object url = kq == null ? null : kq.get("secure_url");
            if (url == null) {
                throw new RestClientException("Cloudinary không trả về secure_url");
            }
            return url.toString();
        } catch (RestClientException e) {
            log.error("Tải ảnh lên Cloudinary thất bại", e);
            throw new AppException(HttpStatus.BAD_GATEWAY, "Không tải được ảnh lên dịch vụ lưu trữ, vui lòng thử lại");
        }
    }

    /** Chữ ký Cloudinary: SHA-1 hex của "a=1&b=2" + apiSecret (tham số đã sắp xếp theo tên). */
    static String kyTen(SortedMap<String, String> thamSo, String apiSecret) {
        String chuoi = thamSo.entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining("&")) + apiSecret;
        try {
            byte[] bam = MessageDigest.getInstance("SHA-1").digest(chuoi.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bam);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
