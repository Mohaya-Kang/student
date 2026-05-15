package com.student.health.service;

import com.student.health.common.BusinessException;
import com.student.health.common.ErrorCode;
import com.student.health.domain.entity.HealthRecord;
import com.student.health.mapper.HealthRecordMapper;
import com.student.health.mapper.StudentInfoMapper;
import com.student.health.vo.HealthRecordListItemVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentHealthRecordQueryService {

    private final StudentInfoMapper studentInfoMapper;
    private final HealthRecordMapper healthRecordMapper;

    @Transactional(readOnly = true)
    public List<HealthRecordListItemVo> listByStudentId(Long studentId) {
        if (studentId == null || studentId < 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "学生 ID 无效");
        }
        studentInfoMapper.findById(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "学生不存在"));
        return healthRecordMapper.selectByStudentIdOrderDesc(studentId).stream()
                .map(StudentHealthRecordQueryService::toVo)
                .toList();
    }

    private static HealthRecordListItemVo toVo(HealthRecord h) {
        return HealthRecordListItemVo.builder()
                .id(h.getId())
                .measureDate(h.getMeasureDate())
                .heightCm(h.getHeightCm())
                .weightKg(h.getWeightKg())
                .bmi(h.getBmi())
                .vitalCapacityMl(h.getVitalCapacityMl())
                .run1000mRaw(h.getRun1000mRaw())
                .run1000mSeconds(h.getRun1000mSeconds())
                .flexStrengthScore(h.getFlexStrengthScore())
                .speedAgilityScore(h.getSpeedAgilityScore())
                .sourceBatch(h.getSourceBatch())
                .build();
    }
}
