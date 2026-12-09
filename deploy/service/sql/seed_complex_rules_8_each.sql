-- 处理分析构件管理：数据去重 / 格式转换 / 异常检测 每类补齐到 8 条
-- 每类 2 条已实现（seed_*），其余 6 条为占位构件（无实现类，不需要执行）

-- ===== 数据去重：补充 5 条占位构件（含原有飞控数据去重清洗共 6 条未实现） =====
DELETE FROM BDST_CLEAN_RULE WHERE RULE_ID IN ('seed_dedup_03','seed_dedup_04','seed_dedup_05','seed_dedup_06','seed_dedup_07');
INSERT INTO BDST_CLEAN_RULE (RULE_ID, RULE_NAME, DESCRIPTION, JAR_NAME, JAR_PATH, JAR_SIZE, VERSION, IMPL_CLASS, STATUS, CREATION_DATE, LAST_UPDATED_DATE, SCENES, CATEGORY) VALUES
('seed_dedup_03', '空值主键剔除构件', '主键字段为空的记录直接剔除（示例构件，暂未实现执行逻辑）', NULL, NULL, NULL, 1, NULL, '20', '2026-12-08 00:30:00', '2026-12-08 00:30:00', 'dedup', '数据清洗'),
('seed_dedup_04', '时间窗口去重构件', '同一主键在指定时间窗口内只保留一条（示例构件，暂未实现执行逻辑）', NULL, NULL, NULL, 1, NULL, '20', '2026-12-08 00:30:00', '2026-12-08 00:30:00', 'dedup', '数据清洗'),
('seed_dedup_05', '多字段组合去重构件', '按多个业务字段组合判断重复并保留一条（示例构件，暂未实现执行逻辑）', NULL, NULL, NULL, 1, NULL, '20', '2026-12-08 00:30:00', '2026-12-08 00:30:00', 'dedup', '数据清洗'),
('seed_dedup_06', '跨源重复识别构件', '多来源数据之间的重复记录识别与合并（示例构件，暂未实现执行逻辑）', NULL, NULL, NULL, 1, NULL, '20', '2026-12-08 00:30:00', '2026-12-08 00:30:00', 'dedup', '数据清洗'),
('seed_dedup_07', '增量批次去重构件', '按批次号做增量数据的重复清理（示例构件，暂未实现执行逻辑）', NULL, NULL, NULL, 1, NULL, '20', '2026-12-08 00:30:00', '2026-12-08 00:30:00', 'dedup', '数据清洗');

-- ===== 格式转换：补充 5 条占位构件（含原有飞控数据格式转换共 6 条未实现） =====
DELETE FROM BDST_CLEAN_RULE WHERE RULE_ID IN ('seed_transform_03','seed_transform_04','seed_transform_05','seed_transform_06','seed_transform_07');
INSERT INTO BDST_CLEAN_RULE (RULE_ID, RULE_NAME, DESCRIPTION, JAR_NAME, JAR_PATH, JAR_SIZE, VERSION, IMPL_CLASS, STATUS, CREATION_DATE, LAST_UPDATED_DATE, SCENES, CATEGORY) VALUES
('seed_transform_03', '日期格式标准化构件', '统一日期时间格式为 yyyy-MM-dd HH:mm:ss（示例构件，暂未实现执行逻辑）', NULL, NULL, NULL, 1, NULL, '20', '2026-12-08 00:30:00', '2026-12-08 00:30:00', 'transform', '数据清洗'),
('seed_transform_04', '数值精度统一构件', '数值字段统一保留指定小数位（示例构件，暂未实现执行逻辑）', NULL, NULL, NULL, 1, NULL, '20', '2026-12-08 00:30:00', '2026-12-08 00:30:00', 'transform', '数据清洗'),
('seed_transform_05', '单位换算构件', '按配置完成单位换算（如 ℃↔K、m↔ft）（示例构件，暂未实现执行逻辑）', NULL, NULL, NULL, 1, NULL, '20', '2026-12-08 00:30:00', '2026-12-08 00:30:00', 'transform', '数据清洗'),
('seed_transform_06', '字符串清洗构件', '去除首尾空格、全半角与大小写规范化（示例构件，暂未实现执行逻辑）', NULL, NULL, NULL, 1, NULL, '20', '2026-12-08 00:30:00', '2026-12-08 00:30:00', 'transform', '数据清洗'),
('seed_transform_07', '坐标精度转换构件', '经纬度坐标精度与坐标系转换（示例构件，暂未实现执行逻辑）', NULL, NULL, NULL, 1, NULL, '20', '2026-12-08 00:30:00', '2026-12-08 00:30:00', 'transform', '数据清洗');

-- ===== 异常检测：删除 3 条冗余数据分析规则，保留 8 条（2 条已实现 + 6 条占位） =====
DELETE FROM BDST_CLEAN_RULE WHERE RULE_ID IN ('rule_ana_anomaly','rule_ana_regression','rule_ana_timeseries');

COMMIT;

SELECT SCENES, COUNT(*) AS CNT FROM BDST_CLEAN_RULE WHERE STATUS = '20' GROUP BY SCENES ORDER BY SCENES;
SELECT RULE_ID, RULE_NAME, SCENES, IMPL_CLASS FROM BDST_CLEAN_RULE WHERE SCENES = 'dedup' ORDER BY RULE_ID;
