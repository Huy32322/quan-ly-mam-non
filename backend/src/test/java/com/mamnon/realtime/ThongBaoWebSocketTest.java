package com.mamnon.realtime;

import com.mamnon.common.HangSo;
import com.mamnon.security.JwtService;
import com.mamnon.service.ThongBaoService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Ngày 6: đẩy thông báo realtime qua STOMP trên máy chủ thật (cổng ngẫu nhiên).
 * Không @Transactional: listener chỉ chạy sau commit => tự xóa thông báo đã tạo ở @AfterEach.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ThongBaoWebSocketTest {

    private static final String HANG_DOI = "/user/queue/thong-bao";

    @LocalServerPort
    private int port;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private ThongBaoService thongBaoService;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private JdbcTemplate jdbc;

    private final WebSocketStompClient stomp = new WebSocketStompClient(new StandardWebSocketClient());
    private final List<StompSession> phien = new ArrayList<>();
    private final List<UUID> dotGui = new ArrayList<>();

    @AfterEach
    void donDep() {
        phien.forEach(s -> {
            if (s.isConnected()) {
                try {
                    s.disconnect();
                } catch (MessageDeliveryException daDong) {
                    // Máy chủ vừa đóng phiên sau khung ERROR (test chặn SEND/SUBSCRIBE), isConnected() chưa kịp đổi
                }
            }
        });
        dotGui.forEach(d -> jdbc.update("DELETE FROM ThongBao WHERE MaDotGui = ?", d));
    }

    private String url() {
        return "ws://localhost:" + port + "/ws";
    }

    private Integer maTaiKhoan(String tenDangNhap) {
        return jdbc.queryForObject("SELECT MaTaiKhoan FROM TaiKhoan WHERE TenDangNhap = ?", Integer.class, tenDangNhap);
    }

    private String tokenPhuHuynh(String tenDangNhap) {
        Map<String, Object> r = jdbc.queryForMap("""
                SELECT tk.MaTaiKhoan, p.MaPhuHuynh FROM TaiKhoan tk JOIN PhuHuynh p ON p.MaTaiKhoan = tk.MaTaiKhoan
                WHERE tk.TenDangNhap = ?""", tenDangNhap);
        return jwtService.taoAccessToken((Integer) r.get("MaTaiKhoan"), tenDangNhap, HangSo.TenVaiTro.PHU_HUYNH,
                null, (Integer) r.get("MaPhuHuynh"));
    }

    /** Lỗi / frame ERROR máy chủ gửi về (nếu có). */
    private final BlockingQueue<String> loi = new LinkedBlockingQueue<>();

    private StompSession ketNoi(String token) throws Exception {
        StompHeaders connect = new StompHeaders();
        if (token != null) {
            connect.add("Authorization", "Bearer " + token);
        }
        StompSession s = stomp.connectAsync(url(), new WebSocketHttpHeaders(), connect, new StompSessionHandlerAdapter() {
            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                loi.add(String.valueOf(headers.getFirst("message")));
            }

            @Override
            public void handleTransportError(StompSession session, Throwable ex) {
                loi.add("transport: " + ex.getMessage());
            }
        }).get(5, TimeUnit.SECONDS);
        phien.add(s);
        return s;
    }

    private BlockingQueue<String> nghe(StompSession s, String dich) throws InterruptedException {
        BlockingQueue<String> nhan = new LinkedBlockingQueue<>();
        s.subscribe(dich, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return byte[].class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                nhan.add(new String((byte[]) payload, StandardCharsets.UTF_8));
            }
        });
        Thread.sleep(300); // chờ SUBSCRIBE tới broker trước khi gửi
        return nhan;
    }

    @Test
    void ketNoiKhongCoHoacSaiToken_BiTuChoi() {
        assertThatThrownBy(() -> ketNoi(null)).isInstanceOf(ExecutionException.class);
        assertThatThrownBy(() -> ketNoi("abc.def.ghi")).isInstanceOf(ExecutionException.class);
        // Refresh token (loai=refresh) không dùng thay access token được
        assertThatThrownBy(() -> ketNoi(jwtService.taoRefreshToken(maTaiKhoan("ph01"))))
                .isInstanceOf(ExecutionException.class);
    }

    @Test
    void chiNguoiNhanDuocDay_SauKhiCommit() throws Exception {
        BlockingQueue<String> ph01 = nghe(ketNoi(tokenPhuHuynh("ph01")), HANG_DOI);
        BlockingQueue<String> ph02 = nghe(ketNoi(tokenPhuHuynh("ph02")), HANG_DOI);

        var kq = thongBaoService.gui("E2E realtime", "Kiểm thử đẩy thông báo", HangSo.LoaiThongBao.NOI_BO,
                ThongBaoService.PhamViGui.caNhan(maTaiKhoan("ph01")));
        dotGui.add(kq.maDotGui());

        String json = ph01.poll(5, TimeUnit.SECONDS);
        assertThat(json).isNotNull().contains("\"tieuDe\":\"E2E realtime\"").contains("\"daDoc\":false")
                .contains("\"maThongBao\":");
        assertThat(ph02.poll(500, TimeUnit.MILLISECONDS)).isNull();
    }

    @Test
    void giaoDichRollback_KhongDayThongBaoMa() throws Exception {
        BlockingQueue<String> ph01 = nghe(ketNoi(tokenPhuHuynh("ph01")), HANG_DOI);

        transactionTemplate.executeWithoutResult(tx -> {
            thongBaoService.gui("E2E rollback", "Không được tới", HangSo.LoaiThongBao.NOI_BO,
                    ThongBaoService.PhamViGui.caNhan(maTaiKhoan("ph01")));
            tx.setRollbackOnly();
        });

        assertThat(ph01.poll(1, TimeUnit.SECONDS)).isNull();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM ThongBao WHERE TieuDe = N'E2E rollback'", Integer.class))
                .isZero();
    }

    @Test
    void khongDuocNgheTopicHayGuiTin() throws Exception {
        StompSession s = ketNoi(tokenPhuHuynh("ph01"));
        nghe(s, "/topic/tat-ca");
        assertThat(loi.poll(3, TimeUnit.SECONDS)).contains("Không có quyền nghe kênh này");

        StompSession s2 = ketNoi(tokenPhuHuynh("ph01"));
        s2.send("/app/bat-ky", "xin chao".getBytes(StandardCharsets.UTF_8));
        String l = loi.poll(3, TimeUnit.SECONDS);
        while (l != null && l.startsWith("transport")) { // lần đóng kết nối của phiên trước
            l = loi.poll(3, TimeUnit.SECONDS);
        }
        assertThat(l).contains("không nhận tin từ người dùng");
    }

    @Test
    void khongDuocNgheHangDoiCuaNguoiKhac() throws Exception {
        StompSession s = ketNoi(tokenPhuHuynh("ph02"));
        nghe(s, "/user/" + maTaiKhoan("ph01") + "/queue/thong-bao");
        assertThat(loi.poll(3, TimeUnit.SECONDS)).contains("Không có quyền nghe kênh này");
    }
}
