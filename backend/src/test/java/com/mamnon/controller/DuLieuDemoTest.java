package com.mamnon.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Ngày 14: dữ liệu demo (02_seed_demo.sql) phải nhất quán với nghiệp vụ trong app, vì seed tự tính hóa đơn bằng SQL.
 * Rollback sau mỗi test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DuLieuDemoTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    /** Chốt sổ lại tháng 9-11/2026 trong app phải ra đúng hóa đơn đã seed: không tạo mới, không tính lại, không hủy. */
    @Test
    void hoaDonDemo_ChotSoLai_KhongDoiGi() throws Exception {
        List<Integer> lopDemo = jdbc.queryForList("""
                SELECT l.MaLop FROM LopHoc l JOIN NamHoc n ON n.MaNamHoc = l.MaNamHoc
                WHERE n.DangHienHanh = 1 AND l.TenLop IN (N'Nhà trẻ 1', N'Mầm 1', N'Chồi 1', N'Lá 1')""", Integer.class);
        assertThat(lopDemo).hasSize(4);
        String token = dangNhap("admin");

        List<String> lech = new ArrayList<>();
        for (int thang = 9; thang <= 11; thang++) {
            for (Integer maLop : lopDemo) {
                long soHoaDon = jdbc.queryForObject(
                        "SELECT COUNT(*) FROM HoaDonHocPhi WHERE MaLop = ? AND Thang = ? AND Nam = 2026", Long.class, maLop, thang);
                assertThat(soHoaDon).as("lớp %d tháng %d có hóa đơn demo", maLop, thang).isPositive();
                String kq = mvc.perform(post("/api/admin/hoc-phi/chot-so").header("Authorization", "Bearer " + token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"thang\":%d,\"nam\":2026,\"maLop\":%d}".formatted(thang, maLop)))
                        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
                for (String truong : List.of("soTaoMoi", "soCapNhat", "soHuy", "soTreChuaDiemDanh")) {
                    int so = JsonPath.read(kq, "$.data." + truong);
                    if (so != 0) {
                        lech.add("lớp %d tháng %d: %s = %d".formatted(maLop, thang, truong, so));
                    }
                }
            }
        }
        assertThat(lech).as("chốt sổ lại khác hóa đơn đã seed").isEmpty();
    }

    /** Hóa đơn đã trả có đúng 1 giao dịch đã xác nhận bằng đúng số tiền; hóa đơn chờ xác nhận có đúng 1 giao dịch chờ. */
    @Test
    void hoaDonDemo_TrangThaiKhopGiaoDich() {
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM HoaDonHocPhi h WHERE h.Nam = 2026 AND h.TrangThaiThanhToan = N'Đã thanh toán'
                  AND NOT EXISTS (SELECT 1 FROM GiaoDichThanhToan g WHERE g.MaHoaDon = h.MaHoaDon
                                  AND g.TrangThaiGiaoDich = N'Đã xác nhận' AND g.SoTien = h.TongTien)""", Long.class))
                .as("hóa đơn đã thanh toán thiếu giao dịch khớp").isZero();
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM HoaDonHocPhi h WHERE h.Nam = 2026 AND h.TrangThaiThanhToan = N'Chờ xác nhận'
                  AND NOT EXISTS (SELECT 1 FROM GiaoDichThanhToan g WHERE g.MaHoaDon = h.MaHoaDon
                                  AND g.TrangThaiGiaoDich = N'Chờ xác nhận')""", Long.class))
                .as("hóa đơn chờ xác nhận thiếu giao dịch chờ").isZero();
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM HoaDonHocPhi h WHERE h.Nam = 2026 AND h.TrangThaiThanhToan = N'Chưa thanh toán'
                  AND EXISTS (SELECT 1 FROM GiaoDichThanhToan g WHERE g.MaHoaDon = h.MaHoaDon
                              AND g.TrangThaiGiaoDich <> N'Từ chối')""", Long.class))
                .as("hóa đơn chưa thanh toán lại có giao dịch").isZero();
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM HoaDonHocPhi h
                WHERE h.Nam = 2026 AND h.TongTien <> (SELECT SUM(c.ThanhTien) FROM ChiTietHoaDon c WHERE c.MaHoaDon = h.MaHoaDon)""",
                Long.class)).as("tổng tiền khác tổng chi tiết").isZero();
    }

    private String dangNhap(String ai) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"dinhDanh\":\"%s\",\"matKhau\":\"123456\"}".formatted(ai))).andReturn();
        return JsonPath.read(r.getResponse().getContentAsString(), "$.data.accessToken");
    }
}
