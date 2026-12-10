package com.mamnon.entity;

import com.mamnon.common.HangSo;
import com.mamnon.config.ThoiGianConfig;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "DonXinNghi")
@Getter
@Setter
@NoArgsConstructor
public class DonXinNghi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maDonNghi;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaTre", nullable = false)
    private TreEm treEm;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaPhuHuynh", nullable = false)
    private PhuHuynh phuHuynh;

    @Column(nullable = false)
    private LocalDate tuNgay;

    @Column(nullable = false)
    private LocalDate denNgay;

    @Column(nullable = false, length = 500)
    private String lyDo;

    /** HangSo.TrangThaiDonNghi */
    @Column(nullable = false, length = 30)
    private String trangThaiDuyet = HangSo.TrangThaiDonNghi.CHO_DUYET;

    @Column(nullable = false, updatable = false)
    private LocalDateTime ngayGui;

    @PrePersist
    void prePersist() {
        if (ngayGui == null) {
            ngayGui = LocalDateTime.now(ThoiGianConfig.MUI_GIO);
        }
    }
}
