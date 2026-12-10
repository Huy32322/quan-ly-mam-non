package com.mamnon.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Trả lỗi 401/403 của tầng Security theo đúng khuôn ApiResponse
 * (các lỗi này xảy ra trước controller nên GlobalExceptionHandler không bắt được).
 */
public final class JsonErrorWriter {

    private JsonErrorWriter() {
    }

    public static AuthenticationEntryPoint chuaDangNhap() {
        return (request, response, ex) -> ghi(response, HttpServletResponse.SC_UNAUTHORIZED,
                "Phiên đăng nhập không hợp lệ hoặc đã hết hạn, vui lòng đăng nhập lại");
    }

    public static AccessDeniedHandler khongCoQuyen() {
        return (request, response, ex) -> ghi(response, HttpServletResponse.SC_FORBIDDEN,
                "Bạn không có quyền truy cập chức năng này");
    }

    private static void ghi(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        // message là hằng số trong code, không chứa ký tự cần escape
        response.getWriter().write("{\"success\":false,\"message\":\"" + message + "\"}");
    }
}
