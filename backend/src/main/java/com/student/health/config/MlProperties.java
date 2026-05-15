package com.student.health.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.ml")
public class MlProperties {

    /**
     * Python ML 服务根地址，如 http://127.0.0.1:5050
     * 未配置则预测仅用 Java 规则，且不调用推荐写入。
     */
    private String baseUrl = "";

    /** 预测成功后是否请求 Python 将推荐写入 recommendation_results */
    private boolean recommendAfterPredict = true;
}
