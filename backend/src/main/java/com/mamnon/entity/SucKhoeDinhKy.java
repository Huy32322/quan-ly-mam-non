package com.mamnon.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "SucKhoeDinhKy")
@Getter
@Setter
@NoArgsConstructor
public class SucKhoeDinhKy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maSucKhoe;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaTre", nullable = false)
    private TreEm treEm;

    @Column(nullable = false)
    private LocalDate ngayDo;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal chieuCaoCm;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal canNangKg;

    /** Tính tự động ở service: kg / (m^2). */
    @Column(precision = 4, scale = 2)
    private BigDecimal chiSoBMI;

    @Column(length = 100)
    private String danhGiaTheChat;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaGiaoVien", nullable = false)
    private GiaoVien giaoVien;
}
