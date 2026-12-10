package com.mamnon.realtime;

import com.mamnon.security.JwtService;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Kiểm soát frame STOMP từ client:
 * <ul>
 *   <li>CONNECT: bắt buộc access token hợp lệ; Principal.getName() = mã tài khoản (để convertAndSendToUser).</li>
 *   <li>SUBSCRIBE: chỉ hàng đợi riêng {@code /user/queue/**}; không cho nghe {@code /topic} hay hàng đợi người khác.</li>
 *   <li>SEND: không hỗ trợ (kênh chỉ để máy chủ đẩy xuống).</li>
 * </ul>
 * Ném lỗi ở đây => Spring gửi frame ERROR rồi đóng kết nối.
 */
@Component
public class XacThucStompInterceptor implements ChannelInterceptor {

    private static final String TIEN_TO_BEARER = "Bearer ";
    private static final String HANG_DOI_RIENG = "/user/queue/";

    private final JwtDecoder jwtDecoder;

    public XacThucStompInterceptor(JwtDecoder jwtDecoder) {
        this.jwtDecoder = jwtDecoder;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor acc = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (acc == null || acc.getCommand() == null) {
            return message; // heartbeat
        }
        StompCommand lenh = acc.getCommand();
        if (lenh == StompCommand.CONNECT || lenh == StompCommand.STOMP) {
            acc.setUser(xacThuc(acc.getFirstNativeHeader("Authorization")));
        } else if (lenh == StompCommand.SUBSCRIBE) {
            if (acc.getUser() == null) {
                throw new MessageDeliveryException("Chưa đăng nhập");
            }
            String dich = acc.getDestination();
            if (dich == null || !dich.startsWith(HANG_DOI_RIENG)) {
                throw new MessageDeliveryException("Không có quyền nghe kênh này");
            }
        } else if (lenh == StompCommand.SEND) {
            throw new MessageDeliveryException("Kênh thông báo không nhận tin từ người dùng");
        }
        return message;
    }

    private UsernamePasswordAuthenticationToken xacThuc(String header) {
        if (header == null || !header.startsWith(TIEN_TO_BEARER)) {
            throw new MessageDeliveryException("Chưa đăng nhập");
        }
        Jwt jwt;
        try {
            jwt = jwtDecoder.decode(header.substring(TIEN_TO_BEARER.length()));
        } catch (JwtException e) {
            throw new MessageDeliveryException("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại");
        }
        String vaiTro = jwt.getClaimAsString(JwtService.CLAIM_VAI_TRO);
        return new UsernamePasswordAuthenticationToken(jwt.getSubject(), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + vaiTro)));
    }
}
