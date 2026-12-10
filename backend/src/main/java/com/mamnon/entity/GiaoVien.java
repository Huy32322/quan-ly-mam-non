package com.mamnon.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "GiaoVien")
@Getter
@Setter
@NoArgsConstructor
public class GiaoVien {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maGiaoVien;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaTaiKhoan", nullable = false, unique = true)
    private TaiKhoan taiKhoan;

    @Column(nullable = false, length = 100)
    private String hoTen;

    @Column(nullable = false)
    private LocalDate ngaySinh;

    /** Nam / Nữ */
    @Column(nullable = false, length = 10)
    private String gioiTinh;

    @Column(length = 100)
    private String chuyenMon;

    @Column(nullable = false)
    private LocalDate ngayVaoLam;
}
