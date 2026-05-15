package com.student.health.controller;

import com.student.health.common.ApiResponse;
import com.student.health.domain.entity.StudentInfo;
import com.student.health.mapper.StudentInfoMapper;
import com.student.health.mapper.SysUserMapper;
import com.student.health.security.AppUserDetails;
import com.student.health.service.AccessControlService;
import com.student.health.service.OperationLogService;
import com.student.health.vo.CurrentUserVo;
import com.student.health.vo.OperationLogPageVo;
import com.student.health.vo.SystemInfoVo;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前用户、系统参数提示、操作日志查询。
 */
@RestController
@RequestMapping("/api/v1/system")
@RequiredArgsConstructor
public class SystemController {

    private final OperationLogService operationLogService;
    private final AccessControlService accessControlService;
    private final SysUserMapper sysUserMapper;
    private final StudentInfoMapper studentInfoMapper;

    @Value("${app.ml.base-url}")
    private String mlBaseUrl;

    @Value("${app.ml.recommend-after-predict:true}")
    private boolean recommendAfterPredict;

    @GetMapping("/me")
    public ApiResponse<CurrentUserVo> me(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof AppUserDetails u) {
            String studentNo = null;
            if (u.getStudentId() != null) {
                studentNo = studentInfoMapper.findById(u.getStudentId())
                        .map(StudentInfo::getStudentNo)
                        .orElse(null);
            }
            return ApiResponse.ok(CurrentUserVo.builder()
                    .username(u.getUsername())
                    .role(u.getRole())
                    .userId(u.getUserId())
                    .studentId(u.getStudentId())
                    .studentNo(studentNo)
                    .build());
        }
        if (authentication == null || authentication.getName() == null) {
            return ApiResponse.ok(CurrentUserVo.builder().username("").role("").build());
        }
        return sysUserMapper.findByUsername(authentication.getName())
                .map(u -> {
                    String studentNo = null;
                    if (u.getStudentId() != null) {
                        studentNo = studentInfoMapper.findById(u.getStudentId())
                                .map(StudentInfo::getStudentNo)
                                .orElse(null);
                    }
                    return ApiResponse.ok(CurrentUserVo.builder()
                            .username(u.getUsername())
                            .role(u.getRole())
                            .userId(u.getId())
                            .studentId(u.getStudentId())
                            .studentNo(studentNo)
                            .build());
                })
                .orElseGet(() -> ApiResponse.ok(CurrentUserVo.builder()
                        .username(authentication.getName())
                        .role("")
                        .build()));
    }

    @GetMapping("/info")
    public ApiResponse<SystemInfoVo> info() {
        return ApiResponse.ok(SystemInfoVo.builder()
                .mlServiceBaseUrl(mlBaseUrl)
                .recommendAfterPredict(recommendAfterPredict)
                .rolesHelp("STUDENT=学生（仅本人档案与预测）；COUNSELOR=辅导员（全校查询、报表、导入）；ADMIN=管理员（含推荐规则维护）。")
                .build());
    }

    @GetMapping("/operation-logs")
    public ApiResponse<OperationLogPageVo> operationLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        accessControlService.assertStaff();
        return ApiResponse.ok(operationLogService.page(page, size));
    }
}
