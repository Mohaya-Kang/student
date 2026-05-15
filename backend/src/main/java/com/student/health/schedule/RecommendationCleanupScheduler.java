package com.student.health.schedule;

import com.student.health.config.RecommendationCleanupProperties;
import com.student.health.service.RecommendationCleanupService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 定时删除过期个性化推荐，减轻库表膨胀与列表噪音。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.recommendation.cleanup.enabled", havingValue = "true")
public class RecommendationCleanupScheduler {

    private final RecommendationCleanupProperties properties;
    private final RecommendationCleanupService recommendationCleanupService;

    @Scheduled(cron = "${app.recommendation.cleanup.cron}")
    public void cleanupStaleRecommendations() {
        int days = Math.max(1, properties.getRetentionDays());
        LocalDateTime cutoff = LocalDateTime.now().minusDays(days);
        long removed = recommendationCleanupService.deleteCreatedBefore(cutoff);
        if (removed > 0) {
            log.info("推荐定时清理：已删除 created_at 早于 {}（保留 {} 天内）的记录 {} 条", cutoff, days, removed);
        } else {
            log.debug("推荐定时清理：无早于 {} 的记录需删除", cutoff);
        }
    }
}
