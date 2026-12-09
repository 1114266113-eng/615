-- 调整已实现的复杂规则：jar 落位 + 按需求替换实现规则
-- 数据去重：主键精确去重 / 相似度去重
UPDATE BDST_CLEAN_RULE SET JAR_NAME='dedup-exact-primary.jar', JAR_PATH='/opt/hkbdst2026/data/complex-rules/seed_dedup_01/v1/dedup-exact-primary.jar', JAR_SIZE=2120 WHERE RULE_ID='seed_dedup_01';
UPDATE BDST_CLEAN_RULE SET JAR_NAME='dedup-fuzzy.jar', JAR_PATH='/opt/hkbdst2026/data/complex-rules/seed_dedup_02/v1/dedup-fuzzy.jar', JAR_SIZE=2204 WHERE RULE_ID='seed_dedup_02';

-- 格式转换：时间戳统一转换 / 日期格式标准化（替换枚举编码映射）
UPDATE BDST_CLEAN_RULE SET JAR_NAME='transform-timestamp.jar', JAR_PATH='/opt/hkbdst2026/data/complex-rules/seed_transform_01/v1/transform-timestamp.jar', JAR_SIZE=2289 WHERE RULE_ID='seed_transform_01';
UPDATE BDST_CLEAN_RULE SET RULE_NAME='日期格式标准化构件',
       DESCRIPTION='把日期时间字符串统一为 yyyy-MM-dd HH:mm:ss，支持 yyyy/MM/dd、yyyy-MM-ddTHH:mm:ss 等格式',
       IMPL_CLASS='com.hkbdst.rule.transform.DateFormatNormalizeTransform',
       JAR_NAME='transform-date-format.jar',
       JAR_PATH='/opt/hkbdst2026/data/complex-rules/seed_transform_02/v1/transform-date-format.jar',
       JAR_SIZE=2700
WHERE RULE_ID='seed_transform_02';
-- 原「日期格式标准化」占位改名为「枚举编码映射」占位，保持每类 8 条
UPDATE BDST_CLEAN_RULE SET RULE_NAME='枚举编码映射构件',
       DESCRIPTION='按编码字典把枚举值映射为目标编码（示例构件，暂未实现执行逻辑）'
WHERE RULE_ID='seed_transform_03';

-- 异常检测：飞控数据异常检测（rule_1796192450959 已有实现）/ 关键字段缺失检测
-- 3σ 构件改为未实现占位
UPDATE BDST_CLEAN_RULE SET IMPL_CLASS=NULL, JAR_NAME=NULL, JAR_PATH=NULL, JAR_SIZE=NULL,
       DESCRIPTION='基于 3σ 原则识别离群点（示例构件，暂未实现执行逻辑）'
WHERE RULE_ID='seed_anomaly_01';
UPDATE BDST_CLEAN_RULE SET JAR_NAME='anomaly-nullcheck.jar', JAR_PATH='/opt/hkbdst2026/data/complex-rules/seed_anomaly_02/v1/anomaly-nullcheck.jar', JAR_SIZE=2112 WHERE RULE_ID='seed_anomaly_02';

COMMIT;

SELECT SCENES, RULE_ID, RULE_NAME, IMPL_CLASS, JAR_NAME FROM BDST_CLEAN_RULE WHERE IMPL_CLASS IS NOT NULL ORDER BY SCENES, RULE_ID;
SELECT SCENES, COUNT(*) AS CNT FROM BDST_CLEAN_RULE WHERE STATUS='20' GROUP BY SCENES ORDER BY SCENES;
