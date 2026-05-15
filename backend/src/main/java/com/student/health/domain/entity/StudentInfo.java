package com.student.health.domain.entity;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentInfo {

    private Long id;
    private Integer classNo;
    /** 学号（校内业务主键，与 id 并存） */
    private String studentNo;
    private String fullName;
    private Byte gender;
    private String college;
    private String major;
    private String classLabel;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Byte isDeleted;
}
