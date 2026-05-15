-- =============================================================================
-- 开发环境示例数据（表已建好、无业务数据时执行）
-- 登录: 用户名 demo 或 viewer，密码均为 123456
-- 请先执行 migration_only_sys_user.sql（若尚无 sys_user 表）
-- 若已存在同名校用户，请先 DELETE FROM sys_user WHERE username IN ('demo','viewer');
-- =============================================================================

SET NAMES utf8mb4;

INSERT INTO `student_info` (`class_no`, `full_name`, `student_no`, `gender`, `college`, `class_label`, `is_deleted`)
VALUES
  (201, '张三', '202101001', 1, '计算机学院', '计科2021-1班', 0),
  (201, '李四', '202101002', 2, '计算机学院', '计科2021-1班', 0),
  (202, '王五', '202102001', 1, '经济学院', '经济2021-2班', 0);

-- 张三：三期体测（用于首页「有氧能力预测指数」历史柱演示）
INSERT INTO `health_record` (
  `student_id`, `measure_date`, `height_cm`, `weight_kg`, `bmi`,
  `vital_capacity_ml`, `run_1000m_raw`, `run_1000m_seconds`,
  `flex_strength_score`, `speed_agility_score`, `source_batch`
)
SELECT s.id, '2024-03-10', 174.50, 69.00, 22.65, 3600, '4''40', 280, 11.80, 220, 'seed'
FROM `student_info` s WHERE s.class_no = 201 AND s.full_name = '张三' LIMIT 1;

INSERT INTO `health_record` (
  `student_id`, `measure_date`, `height_cm`, `weight_kg`, `bmi`,
  `vital_capacity_ml`, `run_1000m_raw`, `run_1000m_seconds`,
  `flex_strength_score`, `speed_agility_score`, `source_batch`
)
SELECT s.id, '2024-06-12', 175.00, 68.80, 22.47, 3700, '4''15', 255, 12.20, 228, 'seed'
FROM `student_info` s WHERE s.class_no = 201 AND s.full_name = '张三' LIMIT 1;

INSERT INTO `health_record` (
  `student_id`, `measure_date`, `height_cm`, `weight_kg`, `bmi`,
  `vital_capacity_ml`, `run_1000m_raw`, `run_1000m_seconds`,
  `flex_strength_score`, `speed_agility_score`, `source_batch`
)
SELECT s.id, '2024-09-15', 175.00, 68.50, 22.37, 3800, '3''40', 220, 12.50, 235, 'seed'
FROM `student_info` s WHERE s.class_no = 201 AND s.full_name = '张三' LIMIT 1;

INSERT INTO `health_record` (
  `student_id`, `measure_date`, `height_cm`, `weight_kg`, `bmi`,
  `vital_capacity_ml`, `run_1000m_raw`, `run_1000m_seconds`,
  `flex_strength_score`, `speed_agility_score`, `source_batch`
)
SELECT s.id, '2024-09-15', 162.00, 52.00, 19.80, 2900, '4''05', 245, 14.20, 198, 'seed'
FROM `student_info` s WHERE s.class_no = 201 AND s.full_name = '李四' LIMIT 1;

INSERT INTO `health_record` (
  `student_id`, `measure_date`, `height_cm`, `weight_kg`, `bmi`,
  `vital_capacity_ml`, `run_1000m_raw`, `run_1000m_seconds`,
  `flex_strength_score`, `speed_agility_score`, `source_batch`
)
SELECT s.id, '2024-09-16', 178.00, 70.00, 22.09, 4100, '3''55', 235, 10.80, 228, 'seed'
FROM `student_info` s WHERE s.class_no = 202 AND s.full_name = '王五' LIMIT 1;

-- 密码 123456 的 BCrypt（与 Spring BCryptPasswordEncoder 兼容）
INSERT INTO `sys_user` (`username`, `password_hash`, `role`, `student_id`)
SELECT 'demo', '$2b$10$22tgZ278twhR5bIDzAHRheXvds5dLAQGA4FUFSQvG6aubXDLy5Jqm', 'STUDENT', s.id
FROM `student_info` s WHERE s.class_no = 201 AND s.full_name = '张三' LIMIT 1;

INSERT INTO `sys_user` (`username`, `password_hash`, `role`, `student_id`)
VALUES ('viewer', '$2b$10$22tgZ278twhR5bIDzAHRheXvds5dLAQGA4FUFSQvG6aubXDLy5Jqm', 'STUDENT', NULL);

-- 管理员（密码同为 123456）；维护推荐规则等接口需要 ROLE_ADMIN
INSERT INTO `sys_user` (`username`, `password_hash`, `role`, `student_id`)
SELECT 'admin', '$2b$10$22tgZ278twhR5bIDzAHRheXvds5dLAQGA4FUFSQvG6aubXDLy5Jqm', 'ADMIN', NULL
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_user` WHERE `username` = 'admin');
