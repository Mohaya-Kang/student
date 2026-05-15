-- =============================================================================
-- 大学生健康预测与个性化推荐系统 — MySQL 表结构（v2）
-- 对齐数据集: dataset/大学生体质健康数据，微观数据，含1513项记录.csv
-- 编码: utf8mb4 | 引擎: InnoDB
-- 说明: 已废弃「国标 35 列」示例表结构；本版按当前微观 CSV（班号/姓名/体测项）建模，便于扩展至更大数据量。
-- =============================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `recommendation_rule_template`;
DROP TABLE IF EXISTS `recommendation_results`;
DROP TABLE IF EXISTS `prediction_results`;
DROP TABLE IF EXISTS `operation_log`;
DROP TABLE IF EXISTS `health_record`;
DROP TABLE IF EXISTS `sys_user`;
DROP TABLE IF EXISTS `student_info`;

-- -----------------------------------------------------------------------------
-- 1. student_info — 学生维度（CSV：班号 + 姓名 在清洗后可唯一标识一条学生）
-- -----------------------------------------------------------------------------
CREATE TABLE `student_info` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `class_no`      INT             NULL COMMENT '班号（CSV「班号」）',
  `full_name`     VARCHAR(64)     NOT NULL COMMENT '姓名',
  `student_no`    VARCHAR(32)     NOT NULL COMMENT '学号（校内唯一，业务主展示）',
  `gender`        TINYINT         NOT NULL COMMENT '性别：1男 2女',
  `college`       VARCHAR(128)    NULL COMMENT '学院（扩展）',
  `major`         VARCHAR(128)    NULL COMMENT '专业（扩展）',
  `class_label`   VARCHAR(64)     NULL COMMENT '班级描述/行政班（扩展）',
  `created_at`    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `is_deleted`    TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否 1是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_student_no` (`student_no`),
  UNIQUE KEY `uk_class_name` (`class_no`, `full_name`),
  KEY `idx_gender` (`gender`),
  KEY `idx_class_no` (`class_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='学生基本信息';

-- -----------------------------------------------------------------------------
-- 1b. sys_user — 登录用户（Spring Security / JWT，依赖 student_info）
-- -----------------------------------------------------------------------------
CREATE TABLE `sys_user` (
  `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `username`        VARCHAR(64)     NOT NULL COMMENT '登录名',
  `password_hash`   VARCHAR(128)    NOT NULL COMMENT 'BCrypt 密码',
  `role`            VARCHAR(32)     NOT NULL DEFAULT 'STUDENT' COMMENT 'STUDENT / COUNSELOR / ADMIN',
  `student_id`      BIGINT UNSIGNED NULL COMMENT '关联 student_info.id',
  `created_at`      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_student` (`student_id`),
  CONSTRAINT `fk_user_student` FOREIGN KEY (`student_id`) REFERENCES `student_info` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户';

-- -----------------------------------------------------------------------------
-- 2. health_record — 单次体测/微观记录（CSV 一行对应一条；measure_date 已包含于表结构）
-- -----------------------------------------------------------------------------
CREATE TABLE `health_record` (
  `id`                      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `student_id`              BIGINT UNSIGNED NOT NULL COMMENT 'student_info.id',
  `measure_date`            DATE            NOT NULL COMMENT '体测业务日期（多期排序、趋势训练；区别于入库时间 created_at）',
  `height_cm`               DECIMAL(6,2)    NOT NULL COMMENT '身高 cm',
  `weight_kg`               DECIMAL(6,2)    NOT NULL COMMENT '体重 kg',
  `bmi`                     DECIMAL(8,4)    NOT NULL COMMENT 'BMI',
  `vital_capacity_ml`       INT             NOT NULL COMMENT '肺活量 ml',
  `run_1000m_raw`           VARCHAR(32)     NOT NULL DEFAULT '' COMMENT '1000米原始成绩，如 3''25',
  `run_1000m_seconds`       INT             NULL COMMENT '1000米折算秒数（导入/脚本解析）',
  `flex_strength_score`     DECIMAL(6,2)    NOT NULL COMMENT '柔韧力量类项目成绩',
  `speed_agility_score`     INT             NOT NULL COMMENT '速度灵巧类项目成绩',
  `extra_json`              JSON            NULL COMMENT '扩展字段',
  `source_batch`            VARCHAR(64)     NULL COMMENT '导入批次号',
  `created_at`              DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`              DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_student` (`student_id`),
  KEY `idx_student_measure` (`student_id`, `measure_date`),
  KEY `idx_bmi` (`bmi`),
  CONSTRAINT `fk_health_student` FOREIGN KEY (`student_id`) REFERENCES `student_info` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='体质健康测量记录';

-- -----------------------------------------------------------------------------
-- 3. prediction_results — 模型预测结果
-- -----------------------------------------------------------------------------
CREATE TABLE `prediction_results` (
  `id`                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `student_id`          BIGINT UNSIGNED NOT NULL,
  `health_record_id`    BIGINT UNSIGNED NULL,
  `model_name`          VARCHAR(64)     NOT NULL DEFAULT '',
  `model_version`       VARCHAR(32)     NOT NULL DEFAULT '1.0.0',
  `predicted_label`     VARCHAR(64)     NOT NULL DEFAULT '',
  `predicted_score`     DECIMAL(8,4)    NULL,
  `probability_json`    JSON            NULL,
  `feature_vector_json` JSON            NULL,
  `inference_ms`        INT UNSIGNED    NULL,
  `status`              TINYINT         NOT NULL DEFAULT 1 COMMENT '1成功 2失败',
  `error_message`       VARCHAR(512)    NULL,
  `created_at`          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_student_created` (`student_id`, `created_at`),
  KEY `idx_health` (`health_record_id`),
  KEY `idx_model` (`model_name`, `model_version`),
  CONSTRAINT `fk_pred_student` FOREIGN KEY (`student_id`) REFERENCES `student_info` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_pred_health` FOREIGN KEY (`health_record_id`) REFERENCES `health_record` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='健康预测结果';

-- -----------------------------------------------------------------------------
-- 4. recommendation_results — 个性化推荐
-- -----------------------------------------------------------------------------
CREATE TABLE `recommendation_results` (
  `id`                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `student_id`        BIGINT UNSIGNED NOT NULL,
  `prediction_id`     BIGINT UNSIGNED NULL,
  `recommend_type`    VARCHAR(32)     NOT NULL DEFAULT 'exercise',
  `title`             VARCHAR(128)    NOT NULL DEFAULT '',
  `content`           TEXT            NULL,
  `priority`          TINYINT         NOT NULL DEFAULT 5,
  `score`             DECIMAL(6,4)    NULL,
  `meta_json`         JSON            NULL,
  `is_applied`        TINYINT         NOT NULL DEFAULT 0,
  `created_at`        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_student_type` (`student_id`, `recommend_type`),
  KEY `idx_pred` (`prediction_id`),
  CONSTRAINT `fk_rec_student` FOREIGN KEY (`student_id`) REFERENCES `student_info` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_rec_pred` FOREIGN KEY (`prediction_id`) REFERENCES `prediction_results` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='推荐结果';

-- -----------------------------------------------------------------------------
-- 5. recommendation_rule_template — 推荐规则模板（可解释、可扩展；与结果表独立）
-- -----------------------------------------------------------------------------
CREATE TABLE `recommendation_rule_template` (
  `id`                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `recommend_type`    VARCHAR(32)     NOT NULL COMMENT '类型：exercise/diet/sleep/general 等',
  `title`             VARCHAR(128)    NOT NULL,
  `content`           TEXT            NULL COMMENT '建议正文模板或说明',
  `priority`          TINYINT         NOT NULL DEFAULT 5 COMMENT '默认优先级 1~9，越大越靠前',
  `enabled`           TINYINT(1)      NOT NULL DEFAULT 1,
  `scenario_hint`     VARCHAR(255)    NULL COMMENT '适用场景简述',
  `sort_order`        INT             NOT NULL DEFAULT 0 COMMENT '同优先级时升序展示',
  `created_at`        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_rule_type_enabled` (`recommend_type`, `enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='推荐规则模板库';

INSERT INTO `recommendation_rule_template`
  (`recommend_type`, `title`, `content`, `priority`, `enabled`, `scenario_hint`, `sort_order`)
VALUES
  ('exercise', '有氧耐力（通用）', '每周安排 3 次中等强度有氧运动（如慢跑、骑行），单次 30～40 分钟；运动前后充分热身与拉伸。', 8, 1, '1000 米成绩偏弱或预测有氧指数偏高', 10),
  ('exercise', '力量与核心', '每周 2 次全身力量训练，配合平板支撑等核心练习；注意动作标准，循序渐进加重。', 6, 1, '速度灵巧尚可但柔韧/力量类分数偏低', 20),
  ('diet', '饮食与体重管理', '三餐规律，控制精制糖与含糖饮料；增加蔬菜与优质蛋白，晚餐不过量。', 7, 1, 'BMI 处于超重或肥胖区间', 30),
  ('sleep', '作息与恢复', '保证 7～8 小时睡眠，减少熬夜；高强度训练日适当增加休息与补水。', 5, 1, '连续训练或学业压力大时', 40),
  ('general', '综合健康提醒', '定期复查体测指标变化；如有基础疾病或不适，请咨询校医院或专科医生。', 4, 1, '所有学生（兜底说明）', 90);

-- -----------------------------------------------------------------------------
-- 6. operation_log — 操作审计（登录、导入、预测、规则维护等）
-- -----------------------------------------------------------------------------
CREATE TABLE `operation_log` (
  `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`         BIGINT UNSIGNED NULL COMMENT 'sys_user.id',
  `username`        VARCHAR(64)     NOT NULL DEFAULT '',
  `role`            VARCHAR(32)     NULL,
  `action`          VARCHAR(64)     NOT NULL,
  `detail`          VARCHAR(512)    NULL,
  `ip`              VARCHAR(45)     NULL,
  `created_at`      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_oplog_created` (`created_at`),
  KEY `idx_oplog_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志';

SET FOREIGN_KEY_CHECKS = 1;
