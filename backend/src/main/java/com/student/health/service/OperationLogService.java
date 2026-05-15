package com.student.health.service;

import com.student.health.domain.entity.OperationLog;
import com.student.health.mapper.OperationLogMapper;
import com.student.health.security.AppUserDetails;
import com.student.health.vo.OperationLogPageVo;
import com.student.health.vo.OperationLogRowVo;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OperationLogService {

    private final OperationLogMapper operationLogMapper;

    @Transactional
    public void append(String action, String detail) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Long userId = null;
        String username = "";
        String role = "";
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails u) {
            userId = u.getUserId();
            username = u.getUsername();
            role = u.getRole();
        } else if (auth != null) {
            username = auth.getName() != null ? auth.getName() : "";
        }
        saveRow(userId, username, role, action, detail);
    }

    /** 登录/注册成功时尚未写入 SecurityContext，仅记登录名 */
    @Transactional
    public void appendAnonymous(String username, String action, String detail) {
        String u = username != null ? username : "";
        saveRow(null, u, null, action, detail);
    }

    private void saveRow(Long userId, String username, String role, String action, String detail) {
        OperationLog row = OperationLog.builder()
                .userId(userId)
                .username(username)
                .role(role)
                .action(action)
                .detail(truncate(detail, 500))
                .ip(clientIp())
                .createdAt(LocalDateTime.now())
                .build();
        operationLogMapper.insert(row);
    }

    @Transactional(readOnly = true)
    public OperationLogPageVo page(int page, int size) {
        int p = Math.max(0, page);
        int s = Math.min(100, Math.max(1, size));
        long total = operationLogMapper.countAll();
        List<OperationLog> rows = operationLogMapper.selectPage(p * s, s);
        int totalPages = s > 0 && total > 0 ? (int) ((total + s - 1) / s) : 0;
        return OperationLogPageVo.builder()
                .totalElements(total)
                .totalPages(totalPages)
                .content(rows.stream().map(this::toRow).toList())
                .build();
    }

    private OperationLogRowVo toRow(OperationLog e) {
        return OperationLogRowVo.builder()
                .id(e.getId())
                .username(e.getUsername())
                .role(e.getRole())
                .action(e.getAction())
                .detail(e.getDetail())
                .ip(e.getIp())
                .createdAt(e.getCreatedAt())
                .build();
    }

    private static String truncate(String s, int max) {
        if (s == null || s.isEmpty()) {
            return s;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static String clientIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) {
                return null;
            }
            HttpServletRequest req = attrs.getRequest();
            String xff = req.getHeader("X-Forwarded-For");
            if (xff != null && !xff.isBlank()) {
                return xff.split(",")[0].trim();
            }
            return req.getRemoteAddr();
        } catch (RuntimeException e) {
            return null;
        }
    }
}
