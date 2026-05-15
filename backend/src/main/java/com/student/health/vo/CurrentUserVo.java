package com.student.health.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CurrentUserVo {

    private String username;
    private String role;
    private Long userId;
    private Long studentId;
    /** 关联学生学号；未关联时为 null */
    private String studentNo;
}
