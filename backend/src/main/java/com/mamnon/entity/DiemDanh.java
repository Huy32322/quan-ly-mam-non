package com.mamnon.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "DiemDanh")
@Getter
@Setter
@NoArgsConstructor
public class DiemDanh {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maDiemDanh;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaTre", nullable = false)
    private TreEm treEm;

    /** Lưu vết lớp tại thời điểm điểm danh. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaLop", nullable = false)
    private LopHoc lopHoc;

    /** UNIQUE theo (MaTre, NgayDiemDanh). */
    @Column(nullable = false)
    private LocalDate ngayDiemDanh;

    /** HangSo.TrangThaiDiemDanh */
    @Column(nullable = false, length = 30)
    private String trangThai;

    private LocalTime gioDen;

    private LocalTime gioVe;

    @Column(length = 100)
    private String nguoiDon;

    /** Căn cứ tính tiền ăn bán trú. */
    @Column(nullable = false)
    private Boolean coAnBanTru = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "NguoiCapNhat", nullable = false)
    private GiaoVien nguoiCapNhat;
}
