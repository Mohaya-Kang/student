package com.student.health.mapper;

import com.student.health.domain.entity.PredictionResult;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface PredictionResultMapper {

    int insert(PredictionResult row);

    PredictionResult selectByIdAndStudentId(@Param("id") Long id, @Param("studentId") Long studentId);

    List<PredictionResult> selectByStudentIdOrderCreatedDesc(@Param("studentId") Long studentId);

    PredictionResult selectFirstByStudentIdAndHealthRecordIdAndStatusAndModelNameNot(
            @Param("studentId") Long studentId,
            @Param("healthRecordId") Long healthRecordId,
            @Param("status") Byte status,
            @Param("excludeModelName") String excludeModelName
    );

    PredictionResult selectFirstByStudentIdAndModelNameOrderCreatedDesc(
            @Param("studentId") Long studentId,
            @Param("modelName") String modelName
    );

    default Optional<PredictionResult> findByIdAndStudentId(Long id, Long studentId) {
        return Optional.ofNullable(selectByIdAndStudentId(id, studentId));
    }
}
