package com.student.health.controller;

import com.student.health.common.ApiResponse;
import com.student.health.dto.request.LoginRequest;
import com.student.health.dto.request.RegisterRequest;
import com.student.health.dto.response.TokenResponse;
import com.student.health.audit.Audited;
import com.student.health.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 认证接口
 *
 * <p>成功响应示例:
 * <pre>
 * POST /api/v1/auth/login
 * {"username":"zhang","password":"secret123"}
 * ->
 * {"success":true,"code":"OK","message":"操作成功","data":{"tokenType":"Bearer","accessToken":"eyJ...","expiresInMs":86400000,"role":"STUDENT"},"timestamp":"..."}
 * </pre>
 *
 * <p>失败示例:
 * <pre>
 * {"success":false,"code":"AUTH_INVALID","message":"用户名或密码错误","data":null,"timestamp":"..."}
 * </pre>
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Audited("AUTH_REGISTER")
    public ApiResponse<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return ApiResponse.okMessage("注册成功");
    }

    @PostMapping("/login")
    @Audited("AUTH_LOGIN")
    public ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }
}
