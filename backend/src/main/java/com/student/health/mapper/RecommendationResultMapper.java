package com.student.health.mapper;

import com.student.health.domain.entity.RecommendationResult;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface RecommendationResultMapper {

    List<RecommendationResult> selectByStudentIdPage(
            @Param("studentId") Long studentId,
            @Param("offset") int offset,
            @Param("limit") int limit
    );

    List<RecommendationResult> selectByStudentIdAndTypePage(
            @Param("studentId") Long studentId,
            @Param("recommendType") String recommendType,
            @Param("offset") int offset,
            @Param("limit") int limit
    );

    int deleteCreatedBefore(@Param("cutoff") LocalDateTime cutoffExclusive);
}
