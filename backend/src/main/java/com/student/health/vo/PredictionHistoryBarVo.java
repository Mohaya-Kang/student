package com.student.health.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 各期体测对应的有氧能力预测指数（0～1），用于历史柱状图。
 * <p>{@code source}：CACHED=库中已保存的体质预测；COMPUTED=当期尚无保存结果、接口内即时推算；NONE=无数据。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PredictionHistoryBarVo {

    /** 横轴短标签，如 2024-06 */
    private String periodLabel;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate measureDate;

    /**
     * 有氧能力预测指数（0～1），越高表示模型判断有氧耐力需加强的倾向越强。
     */
    private Double indexValue;

    private String predictedLabel;

    private Long predictionId;

    private Long healthRecordId;

    private String source;
}
