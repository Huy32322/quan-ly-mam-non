package com.mamnon.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/** Tài khoản đăng nhập. KHÔNG BAO GIỜ trả entity này ra API (chứa mật khẩu băm, refresh token). */
@Entity
@Table(name = "TaiKhoan")
@Getter
@Setter
@NoArgsConstructor
public class TaiKhoan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maTaiKhoan;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, unique = true, length = 50)
    private String tenDangNhap;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 255)
    private String matKhauHash;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 100)
    private String email;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, unique = true, length = 15)
    private String soDienThoai;

    @Column(length = 500)
    private String anhDaiDien;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaVaiTro", nullable = false)
    private VaiTro vaiTro;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 500)
    private String refreshToken;

    /** true: đang hoạt động, false: đã khóa. */
    @Column(nullable = false)
    private Boolean trangThai = true;

    @Column(nullable = false, updatable = false)
    private LocalDateTime ngayTao;

    @PrePersist
    void prePersist() {
        if (ngayTao == null) {
            ngayTao = LocalDateTime.now();
        }
    }
}
