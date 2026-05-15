package com.student.health.mapper;

import com.student.health.domain.entity.RecommendationRuleTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface RecommendationRuleTemplateMapper {

    List<RecommendationRuleTemplate> selectEnabledOrdered();

    List<RecommendationRuleTemplate> selectAllOrdered();

    RecommendationRuleTemplate selectById(@Param("id") Long id);

    int countById(@Param("id") Long id);

    int insert(RecommendationRuleTemplate row);

    int update(RecommendationRuleTemplate row);

    int deleteById(@Param("id") Long id);

    default Optional<RecommendationRuleTemplate> findById(Long id) {
        return Optional.ofNullable(selectById(id));
    }

    default boolean existsById(Long id) {
        return countById(id) > 0;
    }
}
