package com.mamnon.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "PhuHuynh")
@Getter
@Setter
@NoArgsConstructor
public class PhuHuynh {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maPhuHuynh;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaTaiKhoan", nullable = false, unique = true)
    private TaiKhoan taiKhoan;

    @Column(nullable = false, length = 100)
    private String hoTen;

    /** Bố / Mẹ / Ông / Bà / Người giám hộ */
    @Column(nullable = false, length = 30)
    private String quanHeVoiTre;

    @Column(length = 100)
    private String ngheNghiep;

    @Column(nullable = false, length = 255)
    private String diaChi;
}
