package com.student.health.domain.entity;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SysUser {

    private Long id;
    private String username;
    private String passwordHash;
    private String role;
    private Long studentId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
