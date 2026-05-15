package com.student.health.controller;

import com.student.health.common.ApiResponse;
import com.student.health.service.AccessControlService;
import com.student.health.service.StudentDirectoryService;
import com.student.health.service.StudentHealthRecordQueryService;
import com.student.health.service.StudentProfileService;
import com.student.health.vo.HealthRecordListItemVo;
import com.student.health.vo.StudentPageVo;
import com.student.health.vo.StudentProfileVo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 学生目录、画像、体测记录列表
 */
@RestController
@RequestMapping("/api/v1/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentProfileService studentProfileService;
    private final StudentDirectoryService studentDirectoryService;
    private final StudentHealthRecordQueryService studentHealthRecordQueryService;
    private final AccessControlService accessControlService;

    /**
     * 分页学生目录（未删除），可按班号、学院关键字、姓名关键字筛选。
     */
    @GetMapping
    public ApiResponse<StudentPageVo> list(
            @RequestParam(required = false) Integer classNo,
            @RequestParam(required = false) String college,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        accessControlService.assertStaff();
        return ApiResponse.ok(studentDirectoryService.list(classNo, college, keyword, page, size));
    }

    /** 按学号查画像（推荐：前台主入口） */
    @GetMapping("/no/{studentNo}/profile")
    public ApiResponse<StudentProfileVo> profileByStudentNo(@PathVariable String studentNo) {
        accessControlService.assertCanAccessStudentNo(studentNo);
        return ApiResponse.ok(studentProfileService.getProfileByStudentNo(studentNo));
    }

    /** 按学号查体测记录列表 */
    @GetMapping("/no/{studentNo}/health-records")
    public ApiResponse<List<HealthRecordListItemVo>> healthRecordsByStudentNo(@PathVariable String studentNo) {
        accessControlService.assertCanAccessStudentNo(studentNo);
        long id = studentProfileService.resolveStudentIdByStudentNo(studentNo);
        return ApiResponse.ok(studentHealthRecordQueryService.listByStudentId(id));
    }

    @GetMapping("/{id}/profile")
    public ApiResponse<StudentProfileVo> profile(@PathVariable Long id) {
        accessControlService.assertCanAccessStudent(id);
        return ApiResponse.ok(studentProfileService.getProfile(id));
    }

    /** 某学生全部体测记录（按体测日、入库时间倒序） */
    @GetMapping("/{id}/health-records")
    public ApiResponse<List<HealthRecordListItemVo>> healthRecords(@PathVariable Long id) {
        accessControlService.assertCanAccessStudent(id);
        return ApiResponse.ok(studentHealthRecordQueryService.listByStudentId(id));
    }
}
