package com.student.health.mapper;

import com.student.health.domain.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
public interface SysUserMapper {

    SysUser selectByUsername(@Param("username") String username);

    SysUser selectFirstByStudentId(@Param("studentId") Long studentId);

    int countByUsername(@Param("username") String username);

    int insert(SysUser row);

    default Optional<SysUser> findByUsername(String username) {
        return Optional.ofNullable(selectByUsername(username));
    }

    default Optional<SysUser> findFirstByStudentId(Long studentId) {
        return Optional.ofNullable(selectFirstByStudentId(studentId));
    }

    default boolean existsByUsername(String username) {
        return countByUsername(username) > 0;
    }
}
