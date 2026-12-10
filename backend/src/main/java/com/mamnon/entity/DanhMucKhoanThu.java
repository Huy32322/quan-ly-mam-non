package com.mamnon.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "DanhMucKhoanThu")
@Getter
@Setter
@NoArgsConstructor
public class DanhMucKhoanThu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maKhoanThu;

    @Column(nullable = false, length = 100)
    private String tenKhoanThu;

    /** HangSo.LoaiTinhPhi: CoDinhThang / TheoNgayAn */
    @Column(nullable = false, length = 30)
    private String loaiTinhPhi;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal donGia;

    @Column(nullable = false)
    private Boolean dangApDung = true;
}
