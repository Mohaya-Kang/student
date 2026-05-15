package com.student.health.service;

import com.student.health.mapper.RecommendationResultMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class RecommendationCleanupService {

    private final RecommendationResultMapper recommendationResultMapper;

    @Transactional
    public long deleteCreatedBefore(LocalDateTime cutoffExclusive) {
        return recommendationResultMapper.deleteCreatedBefore(cutoffExclusive);
    }
}
