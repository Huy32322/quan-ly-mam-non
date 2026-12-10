package com.mamnon.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Cơ sở kiểm tra quyền sở hữu (Ownership) của giáo viên với lớp học. */
@Entity
@Table(name = "PhanCongGiangDay")
@Getter
@Setter
@NoArgsConstructor
public class PhanCongGiangDay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maPhanCong;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaLop", nullable = false)
    private LopHoc lopHoc;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaGiaoVien", nullable = false)
    private GiaoVien giaoVien;

    /** HangSo.VaiTroLop: Giáo viên chủ nhiệm / Giáo viên phụ */
    @Column(nullable = false, length = 50)
    private String vaiTroLop;
}
