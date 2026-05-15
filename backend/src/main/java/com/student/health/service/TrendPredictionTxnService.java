package com.student.health.service;

import com.student.health.domain.entity.PredictionResult;
import com.student.health.mapper.PredictionResultMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 趋势预测落库单独事务，提交后再调 Python 写推荐，避免与 FK/未提交行相关的锁等待超时。
 */
@Service
@RequiredArgsConstructor
public class TrendPredictionTxnService {

    private final PredictionResultMapper predictionResultMapper;

    @Transactional
    public PredictionResult save(PredictionResult entity) {
        predictionResultMapper.insert(entity);
        return entity;
    }
}
