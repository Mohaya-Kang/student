package com.student.health.domain.entity;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OperationLog {

    private Long id;
    private Long userId;
    private String username;
    private String role;
    private String action;
    private String detail;
    private String ip;
    private LocalDateTime createdAt;
}
