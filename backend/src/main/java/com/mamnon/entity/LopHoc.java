package com.mamnon.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "LopHoc")
@Getter
@Setter
@NoArgsConstructor
public class LopHoc {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maLop;

    /** UNIQUE theo (TenLop, MaNamHoc). */
    @Column(nullable = false, length = 50)
    private String tenLop;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaKhoi", nullable = false)
    private KhoiLop khoi;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaNamHoc", nullable = false)
    private NamHoc namHoc;

    @Column(nullable = false)
    private Integer siSoToiDa;

    @Column(length = 50)
    private String phongHoc;
}
