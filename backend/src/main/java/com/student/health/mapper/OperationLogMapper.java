package com.student.health.mapper;

import com.student.health.domain.entity.OperationLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface OperationLogMapper {

    int insert(OperationLog row);

    long countAll();

    List<OperationLog> selectPage(@Param("offset") int offset, @Param("limit") int limit);
}
