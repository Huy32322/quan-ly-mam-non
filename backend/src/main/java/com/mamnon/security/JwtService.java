package com.mamnon.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Phát hành và kiểm tra JWT (HS256).
 * <ul>
 *   <li>Access token (claim loai=access): sống ngắn, mang vai trò + mã hồ sơ để kiểm tra quyền không cần query.</li>
 *   <li>Refresh token (claim loai=refresh): sống dài, chỉ chứa mã tài khoản; CSDL lưu SHA-256 của nó.</li>
 * </ul>
 * Hai loại được phân biệt bằng claim "loai" nên không thể dùng refresh token thay access token và ngược lại.
 */
@Service
public class JwtService {

    public static final String ISSUER = "mamnon-hoanang";
    public static final String CLAIM_LOAI = "loai";
    public static final String CLAIM_VAI_TRO = "vaiTro";
    public static final String CLAIM_TEN_DANG_NHAP = "tenDangNhap";
    public static final String CLAIM_MA_GIAO_VIEN = "maGiaoVien";
    public static final String CLAIM_MA_PHU_HUYNH = "maPhuHuynh";
    private static final String LOAI_ACCESS = "access";
    private static final String LOAI_REFRESH = "refresh";

    private final JwtProperties props;
    private final SecretKey key;
    private final JwtEncoder encoder;
    private final JwtDecoder refreshDecoder;

    public JwtService(JwtProperties props) {
        this.props = props;
        byte[] bytes = Base64.getDecoder().decode(props.secret());
        if (bytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret phải là Base64 của khóa tối thiểu 32 byte");
        }
        this.key = new SecretKeySpec(bytes, "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        this.refreshDecoder = taoDecoder(LOAI_REFRESH);
    }

    /** Decoder cho access token, dùng bởi Resource Server (SecurityConfig). */
    public JwtDecoder accessTokenDecoder() {
        return taoDecoder(LOAI_ACCESS);
    }

    private JwtDecoder taoDecoder(String loai) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(ISSUER),
                new JwtClaimValidator<String>(CLAIM_LOAI, loai::equals)));
        return decoder;
    }

    public String taoAccessToken(Integer maTaiKhoan, String tenDangNhap, String vaiTro,
                                 Integer maGiaoVien, Integer maPhuHuynh) {
        Instant now = Instant.now();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(maTaiKhoan))
                .issuedAt(now)
                .expiresAt(now.plus(props.accessTokenTtl()))
                .claim(CLAIM_LOAI, LOAI_ACCESS)
                .claim(CLAIM_TEN_DANG_NHAP, tenDangNhap)
                .claim(CLAIM_VAI_TRO, vaiTro);
        if (maGiaoVien != null) {
            claims.claim(CLAIM_MA_GIAO_VIEN, maGiaoVien);
        }
        if (maPhuHuynh != null) {
            claims.claim(CLAIM_MA_PHU_HUYNH, maPhuHuynh);
        }
        return ma(claims.build());
    }

    public String taoRefreshToken(Integer maTaiKhoan) {
        Instant now = Instant.now();
        return ma(JwtClaimsSet.builder()
                .issuer(ISSUER)
                .id(UUID.randomUUID().toString()) // mỗi token khác nhau kể cả cấp trong cùng 1 giây
                .subject(String.valueOf(maTaiKhoan))
                .issuedAt(now)
                .expiresAt(now.plus(props.refreshTokenTtl()))
                .claim(CLAIM_LOAI, LOAI_REFRESH)
                .build());
    }

    /** Kiểm tra chữ ký, hạn dùng, issuer và loai=refresh. Ném JwtException nếu không hợp lệ. */
    public Jwt giaiMaRefreshToken(String token) {
        return refreshDecoder.decode(token);
    }

    public long accessTokenTtlGiay() {
        return props.accessTokenTtl().toSeconds();
    }

    /** CSDL chỉ lưu SHA-256 của refresh token: lộ CSDL cũng không dùng được token. */
    public static String bam(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private String ma(JwtClaimsSet claims) {
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
