package com.student.health.controller;

import com.student.health.common.ApiResponse;
import com.student.health.service.AccessControlService;
import com.student.health.service.ReportOverviewService;
import com.student.health.vo.ReportOverviewVo;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

/**
 * 统计报表：班级 / 学院聚合；支持按体测业务日筛选；体测明细 CSV 导出。
 */
@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportOverviewService reportOverviewService;
    private final AccessControlService accessControlService;

    @GetMapping("/overview")
    public ApiResponse<ReportOverviewVo> overview(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String college,
            @RequestParam(required = false) Integer classNo
    ) {
        accessControlService.assertStaff();
        return ApiResponse.ok(reportOverviewService.buildOverview(from, to, college, classNo));
    }

    /**
     * 导出体测明细 CSV（UTF-8 BOM）。查询参数与 overview 一致，按 measure_date 过滤。
     */
    @GetMapping(value = "/export-detail.csv", produces = "text/csv;charset=UTF-8")
    public void exportDetailCsv(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String college,
            @RequestParam(required = false) Integer classNo,
            HttpServletResponse response
    ) throws IOException {
        accessControlService.assertStaff();
        String filename = "体测明细.csv";
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader(
                HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + filename + "\"; filename*=UTF-8''" + encoded
        );
        reportOverviewService.writeDetailCsv(response.getOutputStream(), from, to, college, classNo);
    }
}
