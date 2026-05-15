package com.student.health.service;

import com.student.health.domain.entity.StudentInfo;
import com.student.health.dto.query.HealthRecordAggRow;
import com.student.health.mapper.HealthRecordMapper;
import com.student.health.mapper.StudentInfoMapper;
import com.student.health.vo.StudentListRowVo;
import com.student.health.vo.StudentPageVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StudentDirectoryService {

    private final StudentInfoMapper studentInfoMapper;
    private final HealthRecordMapper healthRecordMapper;

    @Transactional(readOnly = true)
    public StudentPageVo list(Integer classNo, String college, String keyword, int page, int size) {
        int capped = Math.min(Math.max(size, 1), 100);
        int p = Math.max(page, 0);
        String kw = keyword != null && !keyword.isBlank() ? keyword.trim() : null;
        String col = college != null && !college.isBlank() ? college.trim() : null;

        long total = studentInfoMapper.countSearch(classNo, kw, col);
        List<StudentInfo> content = studentInfoMapper.selectSearchPage(classNo, kw, col, p * capped, capped);
        int totalPages = capped > 0 && total > 0 ? (int) ((total + capped - 1) / capped) : 0;

        List<Long> ids = content.stream().map(StudentInfo::getId).toList();
        Map<Long, HealthAgg> agg = summarize(ids);

        List<StudentListRowVo> rows = content.stream()
                .map(s -> toRow(s, agg.get(s.getId())))
                .toList();

        return StudentPageVo.builder()
                .content(rows)
                .totalElements(total)
                .totalPages(totalPages)
                .number(p)
                .size(capped)
                .build();
    }

    private Map<Long, HealthAgg> summarize(List<Long> studentIds) {
        Map<Long, HealthAgg> map = new HashMap<>();
        if (studentIds == null || studentIds.isEmpty()) {
            return map;
        }
        for (HealthRecordAggRow row : healthRecordMapper.summarizeByStudentIds(studentIds)) {
            Long sid = row.getStudentId();
            long cnt = row.getRecordCount() == null ? 0L : row.getRecordCount();
            LocalDate last = row.getLastMeasureDate();
            map.put(sid, new HealthAgg(cnt, last));
        }
        return map;
    }

    private static StudentListRowVo toRow(StudentInfo s, HealthAgg agg) {
        HealthAgg a = agg != null ? agg : HealthAgg.EMPTY;
        return StudentListRowVo.builder()
                .id(s.getId())
                .studentNo(s.getStudentNo())
                .classNo(s.getClassNo())
                .classLabel(s.getClassLabel())
                .fullName(s.getFullName())
                .gender(s.getGender() == null ? null : s.getGender().intValue())
                .college(s.getCollege())
                .healthRecordCount(a.count())
                .lastMeasureDate(a.lastMeasureDate())
                .build();
    }

    private record HealthAgg(long count, LocalDate lastMeasureDate) {
        static final HealthAgg EMPTY = new HealthAgg(0L, null);
    }
}
