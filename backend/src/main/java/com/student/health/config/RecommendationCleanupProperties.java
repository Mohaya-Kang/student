package com.student.health.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 定时清理 {@code recommendation_results}：删除早于「当前时间 − retentionDays」的记录。
 */
@Data
@ConfigurationProperties(prefix = "app.recommendation.cleanup")
public class RecommendationCleanupProperties {

    /** 是否注册定时任务；false 时不启动清理 */
    private boolean enabled = false;

    /** 保留最近多少天内的推荐（更早的删除） */
    private int retentionDays = 30;

    /**
     * Spring 6 域 cron，默认每天 04:00（服务器时区，一般为 Asia/Shanghai）。
     * 示例：0 0 4 * * ? 表示每天 4 点。
     */
    private String cron = "0 0 4 * * ?";
}
