package com.mamnon.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Ngày 9: thực đơn tuần. Dữ liệu mẫu có thực đơn 07-11/12/2026 cho 4 khối. Ghi vào các tuần năm 2099 (rollback).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ThucDonControllerTest {

    private static final LocalDate TUAN_MAU = LocalDate.of(2026, 12, 7);
    private static final LocalDate TUAN_TEST = LocalDate.of(2099, 6, 3).with(DayOfWeek.MONDAY);

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    private final Map<String, String> token = new HashMap<>();
    private Integer khoiLa;
    private Integer khang;

    @BeforeEach
    void chuanBi() {
        khoiLa = jdbc.queryForObject("SELECT MaKhoi FROM KhoiLop WHERE TenKhoi = N'Khối Lá'", Integer.class);
        khang = jdbc.queryForObject("SELECT MaTre FROM TreEm WHERE HoTen = N'Nguyễn Minh Khang'", Integer.class);
        jdbc.update("DELETE FROM ThucDon WHERE NgayApDung >= '2099-01-01'");
    }

    private String tk(String dinhDanh) throws Exception {
        if (!token.containsKey(dinhDanh)) {
            MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"dinhDanh\":\"%s\",\"matKhau\":\"123456\"}".formatted(dinhDanh))).andReturn();
            token.put(dinhDanh, JsonPath.read(r.getResponse().getContentAsString(), "$.data.accessToken"));
        }
        return token.get(dinhDanh);
    }

    private ResultActions goi(String ai, AbstractMockHttpServletRequestBuilder<?> req, String json) throws Exception {
        req.header("Authorization", "Bearer " + tk(ai));
        if (json != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(req);
    }

    private ResultActions luu(LocalDate ngay, Integer maKhoi, String trua) throws Exception {
        return goi("admin", put("/api/admin/thuc-don"), """
                {"maKhoi":%d,"ngayApDung":"%s","buaSang":"Phở gà","buaTrua":"%s","buaXe":"Sữa chua",
                 "tongCalo":1100,"ghiChu":"  "}""".formatted(maKhoi, ngay, trua));
    }

    @Test
    void xemTuan_chuanHoaVeThuHai() throws Exception {
        goi("admin", get("/api/admin/thuc-don").param("tuan", "2026-12-10"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tuNgay").value("2026-12-07"))
                .andExpect(jsonPath("$.data.denNgay").value("2026-12-11"))
                .andExpect(jsonPath("$.data.dsKhoi.length()").value(4))
                .andExpect(jsonPath("$.data.ds.length()").value(20))
                .andExpect(jsonPath("$.data.ds[?(@.ngayApDung == '2026-12-10' && @.tenKhoi == 'Khối Lá')].buaTrua")
                        .value(contains(containsString("tôm rim"))));
        goi("admin", get("/api/admin/thuc-don").param("tuan", TUAN_TEST.toString()), null)
                .andExpect(jsonPath("$.data.ds.length()").value(0))
                .andExpect(jsonPath("$.data.suaDuoc").value(true));
    }

    @Test
    void taoSuaXoa_vaKiemTraNgay() throws Exception {
        Integer ma = JsonPath.read(luu(TUAN_TEST, khoiLa, "Cơm, cá kho").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ghiChu").value(nullValue()))
                .andReturn().getResponse().getContentAsString(), "$.data.maThucDon");
        // Lưu lại cùng ngày + khối => sửa chính dòng đó
        luu(TUAN_TEST, khoiLa, "Cơm, gà rán").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maThucDon").value(ma))
                .andExpect(jsonPath("$.data.buaTrua").value("Cơm, gà rán"));
        goi("admin", get("/api/admin/thuc-don").param("tuan", TUAN_TEST.plusDays(2).toString()), null)
                .andExpect(jsonPath("$.data.ds.length()").value(1));

        luu(TUAN_TEST.plusDays(5), khoiLa, "x").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("thứ 2 - thứ 6")));
        luu(TUAN_MAU, khoiLa, "x").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("đã qua")));
        luu(TUAN_TEST, 9999, "x").andExpect(status().isNotFound());
        luu(TUAN_TEST, khoiLa, " ").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.buaTrua").exists());
        goi("admin", put("/api/admin/thuc-don"), """
                {"maKhoi":%d,"ngayApDung":"%s","buaSang":"a","buaTrua":"b","buaXe":"c","tongCalo":-5}"""
                .formatted(khoiLa, TUAN_TEST)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tongCalo").exists());

        Integer maCu = jdbc.queryForObject("SELECT TOP 1 MaThucDon FROM ThucDon WHERE NgayApDung = '2026-12-07'", Integer.class);
        goi("admin", delete("/api/admin/thuc-don/" + maCu), null).andExpect(status().isBadRequest());
        goi("admin", delete("/api/admin/thuc-don/" + ma), null).andExpect(status().isOk());
        goi("admin", delete("/api/admin/thuc-don/" + ma), null).andExpect(status().isNotFound());
    }

    @Test
    void saoChepTuan_khongGhiDe() throws Exception {
        luu(TUAN_TEST.plusDays(1), khoiLa, "Món riêng thứ ba").andExpect(status().isOk());
        String saoChep = """
                {"tuTuan":"%s","denTuan":"%s"}""";
        goi("admin", post("/api/admin/thuc-don/sao-chep"), saoChep.formatted(TUAN_MAU, TUAN_TEST.plusDays(3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soThucDon").value(19))
                .andExpect(jsonPath("$.message").value("Đã sao chép 19 thực đơn"));
        goi("admin", get("/api/admin/thuc-don").param("tuan", TUAN_TEST.toString()), null)
                .andExpect(jsonPath("$.data.ds.length()").value(20))
                .andExpect(jsonPath("$.data.ds[?(@.ngayApDung == '%s' && @.maKhoi == %d)].buaTrua"
                        .formatted(TUAN_TEST.plusDays(1), khoiLa)).value(contains("Món riêng thứ ba")));
        goi("admin", post("/api/admin/thuc-don/sao-chep"), saoChep.formatted(TUAN_MAU, TUAN_TEST))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.soThucDon").value(0));

        goi("admin", post("/api/admin/thuc-don/sao-chep"), saoChep.formatted(TUAN_TEST, TUAN_TEST.plusDays(1)))
                .andExpect(status().isBadRequest());
        goi("admin", post("/api/admin/thuc-don/sao-chep"), saoChep.formatted(TUAN_TEST, "2026-11-30"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(containsString("đã qua")));
        goi("admin", post("/api/admin/thuc-don/sao-chep"), saoChep.formatted("2098-01-05", TUAN_TEST.plusWeeks(1)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(containsString("chưa có thực đơn")));
    }

    @Test
    void phuHuynhXemTheoKhoiCuaCon_nhacDiUng() throws Exception {
        // Khang: Lá 1, "Dị ứng tôm, cua"
        goi("ph01", get("/api/phu-huynh/con/" + khang + "/thuc-don").param("tuan", "2026-12-08"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tenKhoi").value("Khối Lá"))
                .andExpect(jsonPath("$.data.tienSuDiUng").value("Dị ứng tôm, cua"))
                .andExpect(jsonPath("$.data.ds.length()").value(5))
                .andExpect(jsonPath("$.data.ds[?(@.ngayApDung == '2026-12-10')].canhBaoDiUng").value(contains(contains("tôm"))))
                .andExpect(jsonPath("$.data.ds[?(@.ngayApDung == '2026-12-09')].canhBaoDiUng").value(contains(contains("cua"))))
                .andExpect(jsonPath("$.data.ds[?(@.ngayApDung == '2026-12-07')].canhBaoDiUng").value(contains(empty())));
        goi("ph02", get("/api/phu-huynh/con/" + khang + "/thuc-don"), null).andExpect(status().isForbidden());
        goi("gv01", get("/api/admin/thuc-don"), null).andExpect(status().isForbidden());
        goi("ph01", put("/api/admin/thuc-don"), "{}").andExpect(status().isForbidden());
    }
}
