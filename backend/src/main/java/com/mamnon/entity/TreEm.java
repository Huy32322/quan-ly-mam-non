package com.mamnon.entity;

import com.mamnon.common.HangSo;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;

@Entity
@Table(name = "TreEm")
@Getter
@Setter
@NoArgsConstructor
public class TreEm {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer maTre;

    /** Mã học sinh hiển thị, VD: HS2026001. */
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, unique = true, length = 20)
    private String maHocSinh;

    @Column(nullable = false, length = 100)
    private String hoTen;

    @Column(length = 50)
    private String biDanh;

    @Column(nullable = false)
    private LocalDate ngaySinh;

    @Column(nullable = false, length = 10)
    private String gioiTinh;

    @Column(length = 500)
    private String anhDaiDien;

    @Column(length = 500)
    private String tienSuDiUng;

    @Column(length = 500)
    private String nguoiDuaDonChoPhep;

    /** Ownership của phụ huynh: mọi API phụ huynh đối chiếu qua (MaTre, MaPhuHuynh). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaPhuHuynh", nullable = false)
    private PhuHuynh phuHuynh;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MaLopHienTai", nullable = false)
    private LopHoc lopHienTai;

    @Column(nullable = false, length = 30)
    private String trangThaiHoc = HangSo.TrangThaiHoc.DANG_HOC;
}
