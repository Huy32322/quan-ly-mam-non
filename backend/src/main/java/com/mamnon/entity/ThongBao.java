package com.mamnon.entity;

import com.mamnon.config.ThoiGianConfig;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * [Sửa thiết kế 1] Mỗi dòng là thông báo của ĐÚNG 01 người nhận (trừ tin công khai ChungTruong).
 * Gửi theo khối/lớp = tạo nhiều dòng cùng {@link #maDotGui}; MaKhoi/MaLop chỉ lưu vết phạm vi gửi.
 * Nhờ vậy {@link #daDoc} là trạng thái đọc riêng của từng người.
 */
@Entity
@Table(name = "ThongBao")
@Getter
@Setter
@NoArgsConstructor
public class ThongBao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maThongBao;

    @Column(nullable = false, length = 200)
    private String tieuDe;

    @Lob
    @Column(nullable = false)
    private String noiDung;

    /** HangSo.LoaiThongBao */
    @Column(nullable = false, length = 30)
    private String loaiThongBao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "MaNguoiNhan")
    private TaiKhoan nguoiNhan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "MaKhoi")
    private KhoiLop khoi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "MaLop")
    private LopHoc lopHoc;

    @Column(nullable = false)
    private Boolean daDoc = false;

    @Column(nullable = false, updatable = false)
    private LocalDateTime ngayTao;

    private UUID maDotGui;

    @PrePersist
    void prePersist() {
        if (ngayTao == null) {
            ngayTao = LocalDateTime.now(ThoiGianConfig.MUI_GIO); // giờ Việt Nam kể cả khi máy chủ chạy UTC
        }
    }
}
