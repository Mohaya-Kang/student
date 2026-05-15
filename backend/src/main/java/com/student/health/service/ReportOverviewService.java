package com.student.health.service;

import com.student.health.common.BusinessException;
import com.student.health.common.ErrorCode;
import com.student.health.dto.report.ReportClassAggRow;
import com.student.health.dto.report.ReportCollegeAggRow;
import com.student.health.dto.report.ReportHealthExportRow;
import com.student.health.mapper.HealthRecordMapper;
import com.student.health.mapper.ReportQueryMapper;
import com.student.health.mapper.StudentInfoMapper;
import com.student.health.vo.ClassHealthStatVo;
import com.student.health.vo.CollegeHealthStatVo;
import com.student.health.vo.ReportOverviewVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportOverviewService {

    private static final String[] CSV_HEADER = {
            "学号", "姓名", "班号", "班级", "学院", "性别", "体测日期", "BMI", "身高cm", "体重kg",
            "肺活量ml", "1000米原始", "1000米秒", "柔韧力量", "速度灵巧", "批次"
    };

    private final StudentInfoMapper studentInfoMapper;
    private final HealthRecordMapper healthRecordMapper;
    private final ReportQueryMapper reportQueryMapper;

    public ReportOverviewVo buildOverview(LocalDate from, LocalDate to, String collegeRaw, Integer classNo) {
        validateRange(from, to);
        String collegePat = normalizeCollegeLikePattern(collegeRaw);
        boolean dateFiltered = from != null || to != null;
        boolean orgFiltered = orgFilterActive(collegePat, classNo);
        String collegeEcho = StringUtils.hasText(collegeRaw) ? collegeRaw.trim() : null;

        long totalStudents;
        long totalRecords;
        List<ReportClassAggRow> classRows;
        List<ReportCollegeAggRow> collegeRows;

        if (dateFiltered) {
            totalStudents = reportQueryMapper.countDistinctStudentsWithRecordInMeasureRange(from, to, collegePat, classNo);
            totalRecords = reportQueryMapper.countHealthRecordsInMeasureRange(from, to, collegePat, classNo);
            classRows = reportQueryMapper.aggregateByClassInMeasureRange(from, to, collegePat, classNo);
            collegeRows = reportQueryMapper.aggregateByCollegeInMeasureRange(from, to, collegePat, classNo);
        } else if (orgFiltered) {
            totalStudents = reportQueryMapper.countActiveStudentsFiltered(collegePat, classNo);
            totalRecords = reportQueryMapper.countHealthRecordsForFilteredStudents(collegePat, classNo);
            classRows = reportQueryMapper.aggregateByClassAllTime(collegePat, classNo);
            collegeRows = reportQueryMapper.aggregateByCollegeAllTime(collegePat, classNo);
        } else {
            totalStudents = studentInfoMapper.countActiveStudents();
            totalRecords = healthRecordMapper.countHealthRecordsForActiveStudents();
            classRows = reportQueryMapper.aggregateByClassAllTime(null, null);
            collegeRows = reportQueryMapper.aggregateByCollegeAllTime(null, null);
        }

        return ReportOverviewVo.builder()
                .dateFilterActive(dateFiltered)
                .orgFilterActive(orgFiltered)
                .filterCollege(collegeEcho)
                .filterClassNo(classNo)
                .rangeFrom(from)
                .rangeTo(to)
                .totalActiveStudents(totalStudents)
                .totalHealthRecords(totalRecords)
                .byClass(mapClassRows(classRows))
                .byCollege(mapCollegeRows(collegeRows))
                .build();
    }

    public void writeDetailCsv(OutputStream rawOut, LocalDate from, LocalDate to, String collegeRaw, Integer classNo)
            throws IOException {
        validateRange(from, to);
        String collegePat = normalizeCollegeLikePattern(collegeRaw);
        List<ReportHealthExportRow> rows = reportQueryMapper.listExportDetailRows(from, to, collegePat, classNo);
        try (Writer w = new OutputStreamWriter(rawOut, StandardCharsets.UTF_8)) {
            w.write('\uFEFF');
            w.write(String.join(",", CSV_HEADER));
            w.write("\n");
            for (ReportHealthExportRow r : rows) {
                List<String> cells = new ArrayList<>();
                cells.add(csvCell(r.getStudentNo()));
                cells.add(csvCell(r.getFullName()));
                cells.add(csvNumber(r.getClassNo()));
                cells.add(csvCell(r.getClassLabel()));
                cells.add(csvCell(r.getCollege()));
                cells.add(csvGender(r.getGender()));
                cells.add(csvCell(r.getMeasureDate() != null ? r.getMeasureDate().toString() : ""));
                cells.add(csvDecimal(r.getBmi()));
                cells.add(csvDecimal(r.getHeightCm()));
                cells.add(csvDecimal(r.getWeightKg()));
                cells.add(csvNumber(r.getVitalCapacityMl()));
                cells.add(csvCell(r.getRun1000mRaw()));
                cells.add(csvNumber(r.getRun1000mSeconds()));
                cells.add(csvDecimal(r.getFlexStrengthScore()));
                cells.add(csvNumber(r.getSpeedAgilityScore()));
                cells.add(csvCell(r.getSourceBatch()));
                w.write(String.join(",", cells));
                w.write("\n");
            }
            w.flush();
        }
    }

    private static boolean orgFilterActive(String collegeLikeLower, Integer classNo) {
        return collegeLikeLower != null || classNo != null;
    }

    /** 学院模糊：小写 %keyword%；null 表示不筛选 */
    private static String normalizeCollegeLikePattern(String college) {
        if (!StringUtils.hasText(college)) {
            return null;
        }
        return "%" + college.trim().toLowerCase() + "%";
    }

    private static void validateRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "起始日期不能晚于结束日期");
        }
    }

    private static List<ClassHealthStatVo> mapClassRows(List<ReportClassAggRow> rows) {
        List<ClassHealthStatVo> out = new ArrayList<>();
        if (rows == null) {
            return out;
        }
        for (ReportClassAggRow row : rows) {
            out.add(ClassHealthStatVo.builder()
                    .classNo(row.getClassNo())
                    .studentCount(row.getStudentCount() == null ? 0L : row.getStudentCount())
                    .healthRecordCount(row.getHealthRecordCount() == null ? 0L : row.getHealthRecordCount())
                    .lastMeasureDate(row.getLastMeasureDate())
                    .build());
        }
        return out;
    }

    private static List<CollegeHealthStatVo> mapCollegeRows(List<ReportCollegeAggRow> rows) {
        List<CollegeHealthStatVo> out = new ArrayList<>();
        if (rows == null) {
            return out;
        }
        for (ReportCollegeAggRow row : rows) {
            String college = row.getCollege() == null ? "" : row.getCollege();
            out.add(CollegeHealthStatVo.builder()
                    .college(college)
                    .studentCount(row.getStudentCount() == null ? 0L : row.getStudentCount())
                    .healthRecordCount(row.getHealthRecordCount() == null ? 0L : row.getHealthRecordCount())
                    .lastMeasureDate(row.getLastMeasureDate())
                    .build());
        }
        return out;
    }

    private static String csvGender(Byte o) {
        if (o == null) {
            return "";
        }
        int g = o.intValue();
        if (g == 1) {
            return "1";
        }
        if (g == 2) {
            return "2";
        }
        return String.valueOf(g);
    }

    private static String csvCell(String s) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        return escapeCsv(t);
    }

    private static String csvNumber(Object o) {
        if (o == null) {
            return "";
        }
        if (o instanceof Number n) {
            return escapeCsv(String.valueOf(n.longValue()));
        }
        return escapeCsv(String.valueOf(o));
    }

    private static String csvDecimal(Object o) {
        if (o == null) {
            return "";
        }
        if (o instanceof BigDecimal bd) {
            return escapeCsv(bd.stripTrailingZeros().toPlainString());
        }
        if (o instanceof Number n) {
            return escapeCsv(String.valueOf(n));
        }
        return escapeCsv(String.valueOf(o));
    }

    private static String escapeCsv(String raw) {
        if (raw == null) {
            return "";
        }
        boolean needQuote = raw.contains(",") || raw.contains("\"") || raw.contains("\r") || raw.contains("\n");
        String s = raw.replace("\"", "\"\"");
        if (needQuote) {
            return "\"" + s + "\"";
        }
        return s;
    }
}
