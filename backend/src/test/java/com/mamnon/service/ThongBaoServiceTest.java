package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import com.mamnon.repository.ThongBaoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Kiểm thử [Sửa thiết kế 1] trên CSDL thật. @Transactional => mỗi test tự rollback.
 */
@SpringBootTest
@Transactional
class ThongBaoServiceTest {

    @Autowired
    private ThongBaoService thongBaoService;
    @Autowired
    private ThongBaoRepository thongBaoRepository;
    @Autowired
    private JdbcTemplate jdbc;

    private int maLop(String tenLop) {
        return jdbc.queryForObject("SELECT MaLop FROM LopHoc WHERE TenLop = ?", Integer.class, tenLop);
    }

    @Test
    void guiTheoLop_MoiPhuHuynhMotDong_DaDocDocLap() {
        int lopChoi = maLop("Chồi 1");
        int soPhuHuynh = jdbc.queryForObject(
                "SELECT COUNT(DISTINCT MaPhuHuynh) FROM TreEm WHERE MaLopHienTai = ? AND TrangThaiHoc = N'Đang học'",
                Integer.class, lopChoi);

        var kq = thongBaoService.gui("Họp phụ huynh", "Họp phụ huynh lớp Chồi 1 lúc 17h thứ Sáu",
                HangSo.LoaiThongBao.NOI_BO, ThongBaoService.PhamViGui.lop(lopChoi));

        assertThat(kq.soNguoiNhan()).isEqualTo(soPhuHuynh);
        assertThat(thongBaoRepository.countByMaDotGui(kq.maDotGui())).isEqualTo(soPhuHuynh);

        // Một phụ huynh đọc -> chỉ dòng của người đó đổi trạng thái
        List<Integer> dong = jdbc.queryForList(
                "SELECT MaThongBao FROM ThongBao WHERE MaDotGui = ? ORDER BY MaThongBao", Integer.class, kq.maDotGui());
        Integer maNguoiNhan = jdbc.queryForObject("SELECT MaNguoiNhan FROM ThongBao WHERE MaThongBao = ?", Integer.class, dong.getFirst());
        thongBaoService.danhDauDaDoc(dong.getFirst(), maNguoiNhan);

        assertThat(thongBaoRepository.countByMaDotGuiAndDaDocTrue(kq.maDotGui())).isEqualTo(1);
    }

    @Test
    void phuHuynhCoHaiConCungKhoi_ChiNhanMotThongBao() {
        // ph01 có 2 con: Lá 1 và Chồi 1 -> gửi toàn trường vẫn chỉ nhận 01 dòng
        int maTkPh01 = jdbc.queryForObject("SELECT MaTaiKhoan FROM TaiKhoan WHERE TenDangNhap = 'ph01'", Integer.class);
        var kq = thongBaoService.gui("Nghỉ lễ", "Nghỉ Tết Dương lịch", HangSo.LoaiThongBao.NOI_BO,
                ThongBaoService.PhamViGui.toanTruong());

        Integer soDongPh01 = jdbc.queryForObject(
                "SELECT COUNT(*) FROM ThongBao WHERE MaDotGui = ? AND MaNguoiNhan = ?", Integer.class, kq.maDotGui(), maTkPh01);
        assertThat(soDongPh01).isEqualTo(1);
        assertThat(kq.soNguoiNhan()).isEqualTo(26);
    }

    @Test
    void nguoiKhacDanhDauDaDoc_BiChan() {
        int maTkPh01 = jdbc.queryForObject("SELECT MaTaiKhoan FROM TaiKhoan WHERE TenDangNhap = 'ph01'", Integer.class);
        int maTkPh02 = jdbc.queryForObject("SELECT MaTaiKhoan FROM TaiKhoan WHERE TenDangNhap = 'ph02'", Integer.class);
        var kq = thongBaoService.gui("Riêng tư", "Chỉ gửi ph01", HangSo.LoaiThongBao.NOI_BO,
                ThongBaoService.PhamViGui.caNhan(maTkPh01));
        Integer maThongBao = jdbc.queryForObject("SELECT MaThongBao FROM ThongBao WHERE MaDotGui = ?", Integer.class, kq.maDotGui());

        assertThatThrownBy(() -> thongBaoService.danhDauDaDoc(maThongBao, maTkPh02)).isInstanceOf(AppException.class);
    }
}
