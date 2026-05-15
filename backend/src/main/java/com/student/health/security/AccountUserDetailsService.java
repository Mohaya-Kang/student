package com.student.health.security;

import com.student.health.domain.entity.StudentInfo;
import com.student.health.domain.entity.SysUser;
import com.student.health.mapper.StudentInfoMapper;
import com.student.health.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AccountUserDetailsService implements UserDetailsService {

    private final SysUserMapper sysUserMapper;
    private final StudentInfoMapper studentInfoMapper;

    /**
     * 支持用户名或学号登录：先按用户名匹配，否则按学号关联到学生档案再查账号。
     */
    @Override
    public UserDetails loadUserByUsername(String loginId) throws UsernameNotFoundException {
        String trimmed = loginId == null ? "" : loginId.trim();
        SysUser u = sysUserMapper.findByUsername(trimmed)
                .or(() -> studentInfoMapper.findActiveByStudentNo(trimmed)
                        .map(StudentInfo::getId)
                        .flatMap(sysUserMapper::findFirstByStudentId))
                .orElseThrow(() -> new UsernameNotFoundException(trimmed));
        return new AppUserDetails(
                u.getUsername(),
                u.getPasswordHash(),
                u.getId(),
                u.getStudentId(),
                u.getRole()
        );
    }
}
