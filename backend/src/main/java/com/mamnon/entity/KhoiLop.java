package com.mamnon.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "KhoiLop")
@Getter
@Setter
@NoArgsConstructor
public class KhoiLop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maKhoi;

    @Column(nullable = false, unique = true, length = 50)
    private String tenKhoi;

    /** Độ tuổi tối thiểu (tháng). */
    @Column(nullable = false)
    private Integer doTuoiTu;

    /** Độ tuổi tối đa (tháng). */
    @Column(nullable = false)
    private Integer doTuoiDen;
}
