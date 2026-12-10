package com.mamnon.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "NamHoc")
@Getter
@Setter
@NoArgsConstructor
public class NamHoc {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maNamHoc;

    @Column(nullable = false, unique = true, length = 20)
    private String tenNamHoc;

    @Column(nullable = false)
    private LocalDate ngayBatDau;

    @Column(nullable = false)
    private LocalDate ngayKetThuc;

    /** Tối đa 01 năm học hiện hành (filtered unique index UX_NamHoc_HienHanh). */
    @Column(nullable = false)
    private Boolean dangHienHanh = false;
}
