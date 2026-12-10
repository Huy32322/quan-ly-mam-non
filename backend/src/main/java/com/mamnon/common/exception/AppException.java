package com.mamnon.common.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

/** Lỗi nghiệp vụ có chủ đích, kèm mã HTTP trả về cho client. */
public class AppException extends RuntimeException {

    private final HttpStatus status;
    /** Dữ liệu kèm theo trả trong trường "errors" của ApiResponse (null nếu không có). */
    private final transient Object errors;

    public AppException(HttpStatus status, String message) {
        this(status, message, null);
    }

    public AppException(HttpStatus status, String message, Object errors) {
        super(message);
        this.status = status;
        this.errors = errors;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public Object getErrors() {
        return errors;
    }

    /**
     * Cảnh báo người dùng có thể bỏ qua (409, errors = {"canhBao": ma}). Frontend hỏi xác nhận rồi gửi lại
     * request kèm cờ bỏ qua, VD xếp trẻ vào lớp lệch độ tuổi.
     */
    public static AppException canhBao(String ma, String message) {
        return new AppException(HttpStatus.CONFLICT, message, Map.of("canhBao", ma));
    }

    public static AppException notFound(String message) {
        return new AppException(HttpStatus.NOT_FOUND, message);
    }

    public static AppException badRequest(String message) {
        return new AppException(HttpStatus.BAD_REQUEST, message);
    }

    public static AppException conflict(String message) {
        return new AppException(HttpStatus.CONFLICT, message);
    }

    public static AppException unauthorized(String message) {
        return new AppException(HttpStatus.UNAUTHORIZED, message);
    }

    public static AppException forbidden(String message) {
        return new AppException(HttpStatus.FORBIDDEN, message);
    }
}
