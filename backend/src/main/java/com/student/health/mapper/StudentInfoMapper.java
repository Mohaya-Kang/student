package com.student.health.mapper;

import com.student.health.domain.entity.StudentInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface StudentInfoMapper {

    StudentInfo selectById(@Param("id") Long id);

    StudentInfo selectByClassNoAndFullName(@Param("classNo") Integer classNo, @Param("fullName") String fullName);

    StudentInfo selectActiveByStudentNo(@Param("studentNo") String studentNo);

    int countByStudentNo(@Param("studentNo") String studentNo);

    long countActiveStudents();

    long countSearch(
            @Param("classNo") Integer classNo,
            @Param("keyword") String keyword,
            @Param("college") String college
    );

    List<StudentInfo> selectSearchPage(
            @Param("classNo") Integer classNo,
            @Param("keyword") String keyword,
            @Param("college") String college,
            @Param("offset") int offset,
            @Param("limit") int limit
    );

    int insert(StudentInfo row);

    default boolean existsByStudentNo(String studentNo) {
        return countByStudentNo(studentNo) > 0;
    }

    default Optional<StudentInfo> findById(Long id) {
        return Optional.ofNullable(selectById(id));
    }

    default Optional<StudentInfo> findByClassNoAndFullName(Integer classNo, String fullName) {
        return Optional.ofNullable(selectByClassNoAndFullName(classNo, fullName));
    }

    default Optional<StudentInfo> findActiveByStudentNo(String studentNo) {
        return Optional.ofNullable(selectActiveByStudentNo(studentNo));
    }
}
