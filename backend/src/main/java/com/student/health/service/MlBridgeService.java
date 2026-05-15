package com.student.health.service;

import com.student.health.config.MlProperties;
import com.student.health.dto.ml.MlPredictRequest;
import com.student.health.dto.ml.MlPredictResponse;
import com.student.health.dto.ml.MlRecommendRequest;
import com.student.health.dto.ml.TrendFeatureDto;
import com.student.health.dto.ml.TrendPredictResponse;
import com.student.health.dto.ml.TrendRecommendSaveDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Optional;

/**
 * 调用本地 Python ML 服务（随机森林预测 + 推荐写入）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MlBridgeService {

    private final MlProperties mlProperties;
    /** 使用 Boot 自动配置的 Builder，才会带上 Jackson 序列化请求体；裸 RestClient.builder() 会导致 body 为空、FastAPI 422 */
    private final RestClient.Builder restClientBuilder;

    public boolean isMlServiceConfigured() {
        String base = mlProperties.getBaseUrl();
        return base != null && !base.isBlank();
    }

    public Optional<MlPredictResponse> predict(MlPredictRequest request) {
        if (!isMlServiceConfigured()) {
            return Optional.empty();
        }
        try {
            RestClient client = restClientBuilder
                    .baseUrl(mlProperties.getBaseUrl().trim())
                    .build();
            MlPredictResponse body = client.post()
                    .uri("/ml/predict")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(MlPredictResponse.class);
            return Optional.ofNullable(body);
        } catch (Exception e) {
            log.warn("ML 预测服务不可用，将回退规则: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public void recommend(MlRecommendRequest request) {
        if (!isMlServiceConfigured() || !mlProperties.isRecommendAfterPredict()) {
            return;
        }
        try {
            RestClient client = restClientBuilder
                    .baseUrl(mlProperties.getBaseUrl().trim())
                    .build();
            client.post()
                    .uri("/ml/recommend")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.warn("ML 推荐写入失败（预测结果已保存）: {}", e.getMessage());
        }
    }

    public Optional<TrendPredictResponse> trendPredict(TrendFeatureDto request) {
        if (!isMlServiceConfigured()) {
            return Optional.empty();
        }
        try {
            RestClient client = restClientBuilder
                    .baseUrl(mlProperties.getBaseUrl().trim())
                    .build();
            TrendPredictResponse body = client.post()
                    .uri("/ml/trend/predict")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(TrendPredictResponse.class);
            return Optional.ofNullable(body);
        } catch (Exception e) {
            log.warn("趋势预测服务不可用: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public void trendRecommendSave(TrendRecommendSaveDto request) {
        if (!isMlServiceConfigured()) {
            return;
        }
        try {
            RestClient client = restClientBuilder
                    .baseUrl(mlProperties.getBaseUrl().trim())
                    .build();
            client.post()
                    .uri("/ml/trend/recommend-save")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.warn("趋势推荐写入失败: {}", e.getMessage());
        }
    }
}
