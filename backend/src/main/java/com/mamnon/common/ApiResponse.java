package com.mamnon.common;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Khuôn phản hồi thống nhất cho mọi API:
 * <pre>{ "success": true, "message": "...", "data": {...}, "errors": {...} }</pre>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(boolean success, String message, T data, Object errors) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, null, data, null);
    }

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data, null);
    }

    public static ApiResponse<Void> error(String message) {
        return new ApiResponse<>(false, message, null, null);
    }

    public static ApiResponse<Void> error(String message, Object errors) {
        return new ApiResponse<>(false, message, null, errors);
    }
}
