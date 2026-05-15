package com.student.health.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TokenResponse {

    private String tokenType;
    private String accessToken;
    private Long expiresInMs;
    private String role;
    /** 学生账号关联学号；辅导员/管理员一般为 null */
    private String studentNo;
}
