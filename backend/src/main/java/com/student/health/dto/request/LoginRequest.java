package com.student.health.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {

    /** 登录账号：学生建议填学号；教职工可填系统用户名（与学号不冲突时也可用用户名） */
    @NotBlank(message = "登录账号不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;
}
