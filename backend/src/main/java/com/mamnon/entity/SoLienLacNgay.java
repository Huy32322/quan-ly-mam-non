package com.mamnon.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "SoLienLacNgay")
@Getter
@Setter
@NoArgsConstructor
public class SoLienLacNgay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maNhatKy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaTre", nullable = false)
    private TreEm treEm;

    /** UNIQUE theo (MaTre, NgayGhiNhan). */
    @Column(nullable = false)
    private LocalDate ngayGhiNhan;

    @Column(length = 100)
    private String tinhTrangAn;

    @Column(length = 100)
    private String tinhTrangNgu;

    @Column(length = 100)
    private String tinhTrangVeSinh;

    @Column(length = 1000)
    private String nhanXetGiaoVien;

    @Column(length = 500)
    private String phanHoiPhuHuynh;

    /** Mảng JSON các URL ảnh, VD: ["https://...","https://..."]. */
    @Lob
    private String albumAnhJson;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaGiaoVien", nullable = false)
    private GiaoVien giaoVien;
}
