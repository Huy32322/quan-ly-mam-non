package com.mamnon.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "ChiTietHoaDon")
@Getter
@Setter
@NoArgsConstructor
public class ChiTietHoaDon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maChiTiet;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaHoaDon", nullable = false)
    private HoaDonHocPhi hoaDon;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaKhoanThu", nullable = false)
    private DanhMucKhoanThu khoanThu;

    /** 1 (phí cố định tháng) hoặc số ngày ăn thực tế. */
    @Column(nullable = false)
    private Integer soLuong;

    /** Lưu cứng đơn giá tại thời điểm chốt sổ. */
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal donGiaApDung;

    /** = soLuong * donGiaApDung (CHECK trong CSDL). */
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal thanhTien;
}
