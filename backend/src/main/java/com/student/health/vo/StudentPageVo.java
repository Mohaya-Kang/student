package com.student.health.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentPageVo {

    private List<StudentListRowVo> content;
    private long totalElements;
    private int totalPages;
    private int number;
    private int size;
}
