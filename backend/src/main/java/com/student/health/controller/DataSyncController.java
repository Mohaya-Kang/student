package com.student.health.controller;

import com.student.health.common.ApiResponse;
import com.student.health.dto.request.HealthSyncBatchRequest;
import com.student.health.audit.Audited;
import com.student.health.service.AccessControlService;
import com.student.health.service.DataSyncService;
import com.student.health.vo.DataSyncResultVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 体测数据批量同步（JSON）。大文件可改为分片上传或异步任务。
 *
 * <p>成功示例:
 * <pre>
 * POST /api/v1/data/sync
 * Authorization: Bearer &lt;token&gt;
 * {"rows":[{"classNo":201,"fullName":"张三","gender":1,...}]}
 * ->
 * {"success":true,"code":"OK","message":"操作成功","data":{"importedStudents":1,"importedHealthRecords":1,"batchId":"..."},"timestamp":"..."}
 * </pre>
 */
@RestController
@RequestMapping("/api/v1/data")
@RequiredArgsConstructor
public class DataSyncController {

    private final DataSyncService dataSyncService;
    private final AccessControlService accessControlService;

    @PostMapping("/sync")
    @Audited("DATA_SYNC")
    public ApiResponse<DataSyncResultVo> sync(@Valid @RequestBody HealthSyncBatchRequest request) {
        accessControlService.assertStaff();
        return ApiResponse.ok(dataSyncService.syncBatch(request));
    }
}
