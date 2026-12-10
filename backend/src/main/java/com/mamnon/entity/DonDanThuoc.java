package com.mamnon.entity;

import com.mamnon.common.HangSo;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "DonDanThuoc")
@Getter
@Setter
@NoArgsConstructor
public class DonDanThuoc {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maDonThuoc;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaTre", nullable = false)
    private TreEm treEm;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaPhuHuynh", nullable = false)
    private PhuHuynh phuHuynh;

    @Column(nullable = false)
    private LocalDate ngayApDung;

    @Column(nullable = false, length = 1000)
    private String chiTietThuoc;

    @Column(length = 500)
    private String anhDonThuoc;

    /** HangSo.TrangThaiUong. "Đã cho uống" bắt buộc có thời điểm + giáo viên (CHECK trong CSDL). */
    @Column(nullable = false, length = 30)
    private String trangThaiUong = HangSo.TrangThaiUong.CHUA_UONG;

    private LocalDateTime thoiGianChoUong;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "MaGiaoVienXacNhan")
    private GiaoVien giaoVienXacNhan;
}
