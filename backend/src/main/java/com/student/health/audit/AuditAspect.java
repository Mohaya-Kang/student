package com.student.health.audit;

import com.student.health.common.ApiResponse;
import com.student.health.dto.request.LoginRequest;
import com.student.health.dto.request.PredictionRunRequest;
import com.student.health.dto.request.TrendRunRequest;
import com.student.health.service.OperationLogService;
import com.student.health.vo.DataSyncResultVo;
import com.student.health.vo.PredictionResultVo;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.List;

@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {

    private final OperationLogService operationLogService;

    @Around("@annotation(audited)")
    public Object around(ProceedingJoinPoint pjp, Audited audited) throws Throwable {
        Object result = pjp.proceed();
        try {
            if (!(result instanceof ApiResponse<?> resp) || !resp.isSuccess()) {
                return result;
            }
            String action = audited.value();
            String detail = buildDetail(pjp, action, resp);
            if ("AUTH_LOGIN".equals(action)) {
                operationLogService.appendAnonymous(loginUsername(pjp), action, detail);
            } else if ("AUTH_REGISTER".equals(action)) {
                operationLogService.appendAnonymous(registerUsername(pjp), action, detail);
            } else {
                operationLogService.append(action, detail);
            }
        } catch (RuntimeException ignored) {
            // 审计失败不影响业务
        }
        return result;
    }

    private static String loginUsername(ProceedingJoinPoint pjp) {
        Object[] args = pjp.getArgs();
        if (args.length > 0 && args[0] instanceof LoginRequest r) {
            return r.getUsername();
        }
        return "";
    }

    private static String registerUsername(ProceedingJoinPoint pjp) {
        Object[] args = pjp.getArgs();
        if (args.length > 0 && args[0] instanceof com.student.health.dto.request.RegisterRequest r) {
            return r.getUsername();
        }
        return "";
    }

    private static String buildDetail(ProceedingJoinPoint pjp, String action, ApiResponse<?> resp) {
        Object[] args = pjp.getArgs();
        Object data = resp.getData();
        return switch (action) {
            case "AUTH_LOGIN" -> "ok";
            case "AUTH_REGISTER" -> registerDetail(args);
            case "DATA_SYNC" -> syncDetail(data);
            case "PREDICTION_RUN" -> predictionRunDetail(args, data);
            case "PREDICTION_BACKFILL" -> backfillDetail(args, data);
            case "TREND_RUN" -> trendDetail(args);
            case "RULE_CREATE", "RULE_UPDATE", "RULE_DELETE" -> ruleDetail(action, args);
            default -> "";
        };
    }

    private static String registerDetail(Object[] args) {
        if (args.length > 0 && args[0] instanceof com.student.health.dto.request.RegisterRequest r) {
            return "user=" + r.getUsername();
        }
        return "";
    }

    private static String syncDetail(Object data) {
        if (data instanceof DataSyncResultVo d) {
            return String.format(
                    "students=%d records=%d batch=%s",
                    d.getImportedStudents(), d.getImportedHealthRecords(),
                    d.getBatchId() != null ? d.getBatchId() : ""
            );
        }
        return "";
    }

    private static String predictionRunDetail(Object[] args, Object data) {
        StringBuilder sb = new StringBuilder();
        if (args.length > 0 && args[0] instanceof PredictionRunRequest r) {
            sb.append("studentId=").append(r.getStudentId());
            if (r.getHealthRecordId() != null) {
                sb.append(" healthRecordId=").append(r.getHealthRecordId());
            }
        }
        if (data instanceof PredictionResultVo p && p.getId() != null) {
            if (!sb.isEmpty()) {
                sb.append(" ");
            }
            sb.append("predictionId=").append(p.getId());
        }
        return sb.toString();
    }

    private static String backfillDetail(Object[] args, Object data) {
        StringBuilder sb = new StringBuilder();
        if (args.length >= 1 && args[0] instanceof Number n) {
            sb.append("studentId=").append(n.longValue());
        }
        if (data instanceof List<?> list) {
            if (!sb.isEmpty()) {
                sb.append(" ");
            }
            sb.append("ran=").append(list.size());
        }
        return sb.toString();
    }

    private static String trendDetail(Object[] args) {
        if (args.length > 0 && args[0] instanceof TrendRunRequest r) {
            return "studentId=" + r.getStudentId();
        }
        return "";
    }

    private static String ruleDetail(String action, Object[] args) {
        if ("RULE_DELETE".equals(action) && args.length > 0) {
            return "id=" + args[0];
        }
        if (("RULE_UPDATE".equals(action)) && args.length > 0) {
            return "id=" + args[0];
        }
        return "";
    }
}
