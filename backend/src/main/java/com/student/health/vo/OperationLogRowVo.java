package com.student.health.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OperationLogRowVo {

    private Long id;
    private String username;
    private String role;
    private String action;
    private String detail;
    private String ip;
    private LocalDateTime createdAt;
}
