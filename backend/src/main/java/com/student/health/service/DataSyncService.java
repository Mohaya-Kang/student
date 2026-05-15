package com.student.health.service;

import com.student.health.domain.entity.HealthRecord;
import com.student.health.domain.entity.StudentInfo;
import com.student.health.dto.request.HealthRowDto;
import com.student.health.dto.request.HealthSyncBatchRequest;
import com.student.health.mapper.HealthRecordMapper;
import com.student.health.mapper.StudentInfoMapper;
import com.student.health.vo.DataSyncResultVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DataSyncService {

    private final StudentInfoMapper studentInfoMapper;
    private final HealthRecordMapper healthRecordMapper;

    @Transactional
    public DataSyncResultVo syncBatch(HealthSyncBatchRequest request) {
        String batchId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        Set<Long> studentIds = new HashSet<>();
        int records = 0;
        for (HealthRowDto row : request.getRows()) {
            StudentInfo st = resolveOrCreateStudent(row);
            studentIds.add(st.getId());
            LocalDate measureDate = row.getMeasureDate() != null ? row.getMeasureDate() : LocalDate.now();
            HealthRecord hr = HealthRecord.builder()
                    .studentId(st.getId())
                    .measureDate(measureDate)
                    .heightCm(row.getHeightCm())
                    .weightKg(row.getWeightKg())
                    .bmi(row.getBmi())
                    .vitalCapacityMl(row.getVitalCapacityMl())
                    .run1000mRaw(row.getRun1000mRaw() != null ? row.getRun1000mRaw() : "")
                    .run1000mSeconds(row.getRun1000mSeconds())
                    .flexStrengthScore(row.getFlexStrengthScore())
                    .speedAgilityScore(row.getSpeedAgilityScore())
                    .sourceBatch(row.getSourceBatch() != null ? row.getSourceBatch() : batchId)
                    .build();
            healthRecordMapper.insert(hr);
            records++;
        }
        return DataSyncResultVo.builder()
                .importedStudents(studentIds.size())
                .importedHealthRecords(records)
                .batchId(batchId)
                .build();
    }

    private StudentInfo resolveOrCreateStudent(HealthRowDto row) {
        if (row.getStudentNo() != null && !row.getStudentNo().isBlank()) {
            Optional<StudentInfo> byNo = studentInfoMapper.findActiveByStudentNo(row.getStudentNo().trim());
            if (byNo.isPresent()) {
                return byNo.get();
            }
        }
        return studentInfoMapper.findByClassNoAndFullName(row.getClassNo(), row.getFullName())
                .orElseGet(() -> {
                    String no = allocateUniqueStudentNo(row);
                    StudentInfo n = StudentInfo.builder()
                            .classNo(row.getClassNo())
                            .fullName(row.getFullName())
                            .studentNo(no)
                            .gender(row.getGender().byteValue())
                            .college(trimOrNull(row.getCollege()))
                            .classLabel(trimOrNull(row.getClassLabel()))
                            .isDeleted((byte) 0)
                            .build();
                    studentInfoMapper.insert(n);
                    return n;
                });
    }

    private String allocateUniqueStudentNo(HealthRowDto row) {
        if (row.getStudentNo() != null && !row.getStudentNo().isBlank()) {
            return row.getStudentNo().trim();
        }
        String no;
        do {
            no = "AUTO-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        } while (studentInfoMapper.existsByStudentNo(no));
        return no;
    }

    private static String trimOrNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
