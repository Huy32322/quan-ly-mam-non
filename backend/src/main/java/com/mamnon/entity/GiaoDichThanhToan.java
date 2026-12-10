package com.mamnon.entity;

import com.mamnon.common.HangSo;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "GiaoDichThanhToan")
@Getter
@Setter
@NoArgsConstructor
public class GiaoDichThanhToan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maGiaoDich;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaHoaDon", nullable = false)
    private HoaDonHocPhi hoaDon;

    /** HangSo.PhuongThucThanhToan: ChuyenKhoan / TienMat */
    @Column(nullable = false, length = 30)
    private String phuongThuc;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal soTien;

    /** URL ảnh biên lai chuyển khoản (bắt buộc với ChuyenKhoan - CHECK trong CSDL). */
    @Column(length = 500)
    private String anhMinhChung;

    @Column(length = 255)
    private String ghiChu;

    /** HangSo.TrangThaiGiaoDich. Chỉ đổi qua GiaoDichThanhToanRepository#xuLy (có điều kiện). */
    @Column(nullable = false, length = 30)
    private String trangThaiGiaoDich = HangSo.TrangThaiGiaoDich.CHO_XAC_NHAN;

    @Column(nullable = false, updatable = false)
    private LocalDateTime thoiGianTao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "NguoiXacNhan")
    private TaiKhoan nguoiXacNhan;

    /** [Sửa thiết kế 2] Thời điểm Admin duyệt / từ chối. */
    private LocalDateTime thoiGianXacNhan;

    @PrePersist
    void prePersist() {
        if (thoiGianTao == null) {
            thoiGianTao = LocalDateTime.now();
        }
    }
}
