package com.student.health.service;

import com.student.health.common.BusinessException;
import com.student.health.common.ErrorCode;
import com.student.health.config.JwtProperties;
import com.student.health.domain.entity.StudentInfo;
import com.student.health.domain.entity.SysUser;
import com.student.health.dto.request.LoginRequest;
import com.student.health.dto.request.RegisterRequest;
import com.student.health.dto.response.TokenResponse;
import com.student.health.mapper.StudentInfoMapper;
import com.student.health.mapper.SysUserMapper;
import com.student.health.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper sysUserMapper;
    private final StudentInfoMapper studentInfoMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final JwtProperties jwtProperties;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public void register(RegisterRequest req) {
        if (sysUserMapper.existsByUsername(req.getUsername())) {
            throw new BusinessException(ErrorCode.AUTH_DUPLICATE);
        }
        Long studentId = null;
        if (req.getClassNo() != null && req.getFullName() != null && req.getGender() != null) {
            StudentInfo st = studentInfoMapper
                    .findByClassNoAndFullName(req.getClassNo(), req.getFullName())
                    .orElseGet(() -> {
                        String no = allocateRegisterStudentNo(req.getUsername());
                        StudentInfo created = StudentInfo.builder()
                                .classNo(req.getClassNo())
                                .fullName(req.getFullName())
                                .studentNo(no)
                                .gender(req.getGender().byteValue())
                                .isDeleted((byte) 0)
                                .build();
                        studentInfoMapper.insert(created);
                        return created;
                    });
            studentId = st.getId();
        }
        SysUser user = SysUser.builder()
                .username(req.getUsername())
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .role("STUDENT")
                .studentId(studentId)
                .build();
        sysUserMapper.insert(user);
    }

    private String allocateRegisterStudentNo(String username) {
        String base = ("REG-" + username).length() <= 32 ? ("REG-" + username) : ("REG-" + username).substring(0, 32);
        String no = base;
        int i = 0;
        while (studentInfoMapper.existsByStudentNo(no)) {
            String suffix = "-" + (++i);
            no = base.substring(0, Math.max(1, 32 - suffix.length())) + suffix;
        }
        return no;
    }

    public TokenResponse login(LoginRequest req) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.getUsername(), req.getPassword())
        );
        SysUser user = sysUserMapper.findByUsername(auth.getName())
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_INVALID));
        String token = jwtTokenProvider.createToken(
                user.getUsername(), user.getId(), user.getRole(), user.getStudentId());
        String studentNo = null;
        if (user.getStudentId() != null) {
            studentNo = studentInfoMapper.findById(user.getStudentId())
                    .map(StudentInfo::getStudentNo)
                    .orElse(null);
        }
        return TokenResponse.builder()
                .tokenType("Bearer")
                .accessToken(token)
                .expiresInMs(jwtProperties.getExpirationMs())
                .role(user.getRole())
                .studentNo(studentNo)
                .build();
    }
}
