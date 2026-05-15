package com.student.health.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SystemInfoVo {

    /** Python 预测/推荐服务根地址（供排查网络） */
    private String mlServiceBaseUrl;
    /** 是否在体质预测后自动请求推荐 */
    private boolean recommendAfterPredict;
    /** 简短说明 */
    private String rolesHelp;
}
