package com.mamnon.entity;

import com.mamnon.common.HangSo;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "HoaDonHocPhi")
@Getter
@Setter
@NoArgsConstructor
public class HoaDonHocPhi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maHoaDon;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaTre", nullable = false)
    private TreEm treEm;

    /** Lưu vết lớp của trẻ tại thời điểm xuất hóa đơn. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaLop", nullable = false)
    private LopHoc lopHoc;

    @Column(nullable = false)
    private Integer thang;

    @Column(nullable = false)
    private Integer nam;

    @Column(nullable = false)
    private Integer soNgayAnThucTe = 0;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal tongTien;

    /**
     * HangSo.TrangThaiHoaDon. KHÔNG đổi sang "Đã thanh toán" bằng setter:
     * dùng HoaDonHocPhiRepository#gachNo (cập nhật có điều kiện, chống duyệt trùng).
     */
    @Column(nullable = false, length = 30)
    private String trangThaiThanhToan = HangSo.TrangThaiHoaDon.CHUA_THANH_TOAN;

    @Column(nullable = false)
    private LocalDate hanThanhToan;

    private LocalDateTime ngayThanhToan;

    @OneToMany(mappedBy = "hoaDon", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ChiTietHoaDon> chiTiet = new ArrayList<>();

    public void themChiTiet(ChiTietHoaDon ct) {
        ct.setHoaDon(this);
        chiTiet.add(ct);
    }
}
