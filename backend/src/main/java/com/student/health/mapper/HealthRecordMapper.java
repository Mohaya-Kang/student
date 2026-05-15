package com.student.health.mapper;

import com.student.health.domain.entity.HealthRecord;
import com.student.health.dto.query.HealthRecordAggRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface HealthRecordMapper {

    HealthRecord selectById(@Param("id") Long id);

    List<HealthRecord> selectByIds(@Param("ids") List<Long> ids);

    List<HealthRecord> selectByStudentIdOrderDesc(@Param("studentId") Long studentId);

    HealthRecord selectFirstByStudentIdOrderDesc(@Param("studentId") Long studentId);

    List<HealthRecordAggRow> summarizeByStudentIds(@Param("ids") List<Long> ids);

    long countHealthRecordsForActiveStudents();

    int insert(HealthRecord row);
}
