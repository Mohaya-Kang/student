package com.student.health.service;

import com.student.health.common.BusinessException;
import com.student.health.common.ErrorCode;
import com.student.health.mapper.StudentInfoMapper;
import com.student.health.security.AppUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AccessControlService {

    private final StudentInfoMapper studentInfoMapper;

    public void assertStaff() {
        Authentication auth = requireAuth();
        if (!isStaff(auth)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "需要辅导员或管理员权限");
        }
    }

    public void assertAdmin() {
        Authentication auth = requireAuth();
        if (!hasRole(auth, "ROLE_ADMIN")) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "需要管理员权限");
        }
    }

    /**
     * 学生仅能访问本人档案（student_info.id）；辅导员/管理员可访问任意学生。
     */
    public void assertCanAccessStudent(long studentId) {
        Authentication auth = requireAuth();
        if (isStaff(auth)) {
            return;
        }
        AppUserDetails user = requireAppUser(auth);
        if (!"STUDENT".equals(user.getRole())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权限");
        }
        if (user.getStudentId() == null) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "账号未关联学生档案，请联系管理员");
        }
        if (!user.getStudentId().equals(studentId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权查看其他学生数据");
        }
    }

    public void assertCanAccessStudentNo(String studentNo) {
        long id = studentInfoMapper.findActiveByStudentNo(studentNo)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "学生不存在"))
                .getId();
        assertCanAccessStudent(id);
    }

    private static Authentication requireAuth() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return auth;
    }

    private static AppUserDetails requireAppUser(Authentication auth) {
        if (auth.getPrincipal() instanceof AppUserDetails u) {
            return u;
        }
        throw new BusinessException(ErrorCode.FORBIDDEN, "请重新登录以更新安全令牌");
    }

    private static boolean isStaff(Authentication auth) {
        return hasRole(auth, "ROLE_ADMIN") || hasRole(auth, "ROLE_COUNSELOR");
    }

    private static boolean hasRole(Authentication auth, String roleAuthority) {
        for (GrantedAuthority a : auth.getAuthorities()) {
            if (roleAuthority.equals(a.getAuthority())) {
                return true;
            }
        }
        return false;
    }
}
