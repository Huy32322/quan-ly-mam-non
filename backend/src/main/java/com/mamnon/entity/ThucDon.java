package com.mamnon.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "ThucDon")
@Getter
@Setter
@NoArgsConstructor
public class ThucDon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maThucDon;

    /** UNIQUE theo (NgayApDung, MaKhoi). */
    @Column(nullable = false)
    private LocalDate ngayApDung;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaKhoi", nullable = false)
    private KhoiLop khoi;

    @Column(nullable = false, length = 255)
    private String buaSang;

    @Column(nullable = false, length = 255)
    private String buaTrua;

    @Column(nullable = false, length = 255)
    private String buaXe;

    private Integer tongCalo;

    @Column(length = 255)
    private String ghiChu;
}
