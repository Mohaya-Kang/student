package com.student.health.mapper;

import com.student.health.dto.report.ReportClassAggRow;
import com.student.health.dto.report.ReportCollegeAggRow;
import com.student.health.dto.report.ReportHealthExportRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface ReportQueryMapper {

    List<ReportClassAggRow> aggregateByClassAllTime(
            @Param("collegePat") String collegeLikeLower,
            @Param("classNo") Integer classNo
    );

    List<ReportClassAggRow> aggregateByClassInMeasureRange(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("collegePat") String collegeLikeLower,
            @Param("classNo") Integer classNo
    );

    List<ReportCollegeAggRow> aggregateByCollegeAllTime(
            @Param("collegePat") String collegeLikeLower,
            @Param("classNo") Integer classNo
    );

    List<ReportCollegeAggRow> aggregateByCollegeInMeasureRange(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("collegePat") String collegeLikeLower,
            @Param("classNo") Integer classNo
    );

    long countHealthRecordsInMeasureRange(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("collegePat") String collegeLikeLower,
            @Param("classNo") Integer classNo
    );

    long countDistinctStudentsWithRecordInMeasureRange(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("collegePat") String collegeLikeLower,
            @Param("classNo") Integer classNo
    );

    long countActiveStudentsFiltered(
            @Param("collegePat") String collegeLikeLower,
            @Param("classNo") Integer classNo
    );

    long countHealthRecordsForFilteredStudents(
            @Param("collegePat") String collegeLikeLower,
            @Param("classNo") Integer classNo
    );

    List<ReportHealthExportRow> listExportDetailRows(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("collegePat") String collegeLikeLower,
            @Param("classNo") Integer classNo
    );
}
