package com.student.health.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    BAD_REQUEST("BAD_REQUEST", "请求参数错误"),
    UNAUTHORIZED("UNAUTHORIZED", "未登录或令牌无效"),
    FORBIDDEN("FORBIDDEN", "无权限"),
    NOT_FOUND("NOT_FOUND", "资源不存在"),
    CONFLICT("CONFLICT", "资源冲突"),
    AUTH_INVALID("AUTH_INVALID", "账号或密码错误"),
    AUTH_DUPLICATE("AUTH_DUPLICATE", "用户名已存在"),
    ML_ERROR("ML_ERROR", "预测服务调用失败"),
    INTERNAL("INTERNAL", "服务器内部错误");

    private final String code;
    private final String message;
}
