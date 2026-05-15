package com.student.health.audit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 成功返回后写入操作日志（见 {@link AuditAspect}） */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Audited {

    /** 动作编码，如 DATA_SYNC、PREDICTION_RUN */
    String value();
}
