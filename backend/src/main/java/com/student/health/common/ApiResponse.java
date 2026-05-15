package com.student.health.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 统一 JSON 响应体。
 *
 * <p>成功示例:
 * <pre>{@code
 * {
 *   "success": true,
 *   "code": "OK",
 *   "message": "操作成功",
 *   "data": { "token": "eyJ..." },
 *   "timestamp": "2026-04-11T01:00:00Z"
 * }
 * }</pre>
 *
 * <p>失败示例:
 * <pre>{@code
 * {
 *   "success": false,
 *   "code": "AUTH_INVALID",
 *   "message": "用户名或密码错误",
 *   "data": null,
 *   "timestamp": "2026-04-11T01:00:00Z"
 * }
 * }</pre>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private boolean success;
    private String code;
    private String message;
    private T data;
    private Instant timestamp;

    public static <T> ApiResponse<T> ok(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .code("OK")
                .message("操作成功")
                .data(data)
                .timestamp(Instant.now())
                .build();
    }

    public static <T> ApiResponse<T> ok(String message, T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .code("OK")
                .message(message)
                .data(data)
                .timestamp(Instant.now())
                .build();
    }

    /** 无 data 的成功响应（如注册） */
    public static ApiResponse<Void> okMessage(String message) {
        return ApiResponse.<Void>builder()
                .success(true)
                .code("OK")
                .message(message)
                .timestamp(Instant.now())
                .build();
    }

    public static <T> ApiResponse<T> fail(String code, String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .code(code)
                .message(message)
                .timestamp(Instant.now())
                .build();
    }

    public static <T> ApiResponse<T> fail(ErrorCode errorCode) {
        return fail(errorCode.getCode(), errorCode.getMessage());
    }

    public static <T> ApiResponse<T> fail(ErrorCode errorCode, String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .code(errorCode.getCode())
                .message(message)
                .timestamp(Instant.now())
                .build();
    }
}
