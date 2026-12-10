package com.mamnon.realtime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.util.List;

/**
 * STOMP qua WebSocket thuần tại /ws (không dùng SockJS).
 * <ul>
 *   <li>Xác thực ở frame CONNECT bằng header {@code Authorization: Bearer <access token>}
 *       ({@link XacThucStompInterceptor}), vì trình duyệt không gửi được header khi bắt tay WebSocket.</li>
 *   <li>Máy chủ chỉ đẩy xuống: client chỉ được SUBSCRIBE {@code /user/queue/**} (hàng đợi riêng của mình).</li>
 *   <li>Simple broker trong bộ nhớ: đủ cho 01 máy chủ (đồ án). Nhiều máy chủ thì đổi sang relay RabbitMQ.</li>
 * </ul>
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    public static final String HANG_DOI_THONG_BAO = "/queue/thong-bao";

    private final List<String> allowedOrigins;
    private final XacThucStompInterceptor xacThucStompInterceptor;
    private final TaskScheduler messageBrokerTaskScheduler;

    public WebSocketConfig(@Value("${app.cors.allowed-origins}") List<String> allowedOrigins,
                           XacThucStompInterceptor xacThucStompInterceptor,
                           @Lazy TaskScheduler messageBrokerTaskScheduler) {
        this.allowedOrigins = allowedOrigins;
        this.xacThucStompInterceptor = xacThucStompInterceptor;
        this.messageBrokerTaskScheduler = messageBrokerTaskScheduler;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Request không có header Origin (proxy Vite, client Java) được coi là cùng origin.
        registry.addEndpoint("/ws").setAllowedOrigins(allowedOrigins.toArray(String[]::new));
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/queue", "/topic")
                .setHeartbeatValue(new long[]{10_000, 10_000})
                .setTaskScheduler(messageBrokerTaskScheduler);
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(xacThucStompInterceptor);
    }
}
