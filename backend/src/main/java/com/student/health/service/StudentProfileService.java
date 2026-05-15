package com.student.health.service;

import com.student.health.common.BusinessException;
import com.student.health.common.ErrorCode;
import com.student.health.domain.entity.HealthRecord;
import com.student.health.domain.entity.StudentInfo;
import com.student.health.mapper.HealthRecordMapper;
import com.student.health.mapper.StudentInfoMapper;
import com.student.health.vo.StudentProfileVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StudentProfileService {

    private final StudentInfoMapper studentInfoMapper;
    private final HealthRecordMapper healthRecordMapper;

    @Transactional(readOnly = true)
    public StudentProfileVo getProfile(Long studentId) {
        StudentInfo st = studentInfoMapper.findById(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "学生不存在"));
        HealthRecord hr = healthRecordMapper.selectFirstByStudentIdOrderDesc(studentId);
        return buildProfileVo(st, hr);
    }

    /**
     * 按学号查画像（与 getProfile(id) 返回结构一致，便于前端以学号为主键）。
     */
    @Transactional(readOnly = true)
    public StudentProfileVo getProfileByStudentNo(String studentNo) {
        if (studentNo == null || studentNo.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "学号不能为空");
        }
        StudentInfo st = studentInfoMapper.findActiveByStudentNo(studentNo.trim())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "未找到该学号对应的学生"));
        HealthRecord hr = healthRecordMapper.selectFirstByStudentIdOrderDesc(st.getId());
        return buildProfileVo(st, hr);
    }

    @Transactional(readOnly = true)
    public Long resolveStudentIdByStudentNo(String studentNo) {
        if (studentNo == null || studentNo.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "学号不能为空");
        }
        return studentInfoMapper.findActiveByStudentNo(studentNo.trim())
                .map(StudentInfo::getId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "未找到该学号对应的学生"));
    }

    private static StudentProfileVo buildProfileVo(StudentInfo st, HealthRecord hr) {
        StudentProfileVo.StudentProfileVoBuilder b = StudentProfileVo.builder()
                .studentId(st.getId())
                .studentNo(st.getStudentNo())
                .fullName(st.getFullName())
                .classNo(st.getClassNo())
                .classLabel(st.getClassLabel())
                .college(st.getCollege())
                .gender(st.getGender() == null ? null : st.getGender().intValue());

        if (hr != null) {
            b.heightCm(hr.getHeightCm())
                    .weightKg(hr.getWeightKg())
                    .bmi(hr.getBmi())
                    .vitalCapacityMl(hr.getVitalCapacityMl())
                    .run1000mRaw(hr.getRun1000mRaw())
                    .run1000mSeconds(hr.getRun1000mSeconds())
                    .flexStrengthScore(hr.getFlexStrengthScore())
                    .speedAgilityScore(hr.getSpeedAgilityScore())
                    .measureDate(hr.getMeasureDate());
        }
        return b.build();
    }
}
