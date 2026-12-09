-- 向 BDST_CLEAN_RULE 插入 6 条启用的复杂规则
-- 每类（dedup / transform / anomaly）2 条
-- STATUS='20' 已启用；SCENES 逗号分隔；IMPL_CLASS/jar_path 留空（前端画布拖入即生效，后续后端执行侧补齐）

DELETE FROM BDST_CLEAN_RULE WHERE RULE_ID LIKE 'seed_%';

-- ======= 数据去重（dedup） =======
INSERT INTO BDST_CLEAN_RULE (
  RULE_ID, RULE_NAME, DESCRIPTION, JAR_NAME, JAR_PATH, JAR_SIZE, VERSION,
  IMPL_CLASS, STATUS, CREATION_DATE, LAST_UPDATED_DATE, SCENES
) VALUES (
  'seed_dedup_01', '主键精确去重构件',
  '按业务主键组合精确去重：所有主键字段完全一致时保留一条；支持多资料集融合去重，按主键集合判定重复。',
  'dedup-exact-primary-1.0.0.jar', '/data/rules/dedup-exact-primary-1.0.0.jar', 0, 1,
  'com.hkbdst.rule.dedup.ExactPrimaryKeyDedup', '20',
  TO_CHAR(SYSDATE,'YYYY-MM-DD HH24:MI:SS'), TO_CHAR(SYSDATE,'YYYY-MM-DD HH24:MI:SS'),
  'dedup'
);
INSERT INTO BDST_CLEAN_RULE (
  RULE_ID, RULE_NAME, DESCRIPTION, JAR_NAME, JAR_PATH, JAR_SIZE, VERSION,
  IMPL_CLASS, STATUS, CREATION_DATE, LAST_UPDATED_DATE, SCENES
) VALUES (
  'seed_dedup_02', '相似度去重构件',
  '基于 Jaccard / Levenshtein 相似度阈值（默认 0.85）对指定字段做模糊去重；适合人名、地址、产品型号等非完全一致字段的重复判定。',
  'dedup-fuzzy-1.1.0.jar', '/data/rules/dedup-fuzzy-1.1.0.jar', 0, 1,
  'com.hkbdst.rule.dedup.FuzzySimilarityDedup', '20',
  TO_CHAR(SYSDATE,'YYYY-MM-DD HH24:MI:SS'), TO_CHAR(SYSDATE,'YYYY-MM-DD HH24:MI:SS'),
  'dedup'
);

-- ======= 格式转换（transform） =======
INSERT INTO BDST_CLEAN_RULE (
  RULE_ID, RULE_NAME, DESCRIPTION, JAR_NAME, JAR_PATH, JAR_SIZE, VERSION,
  IMPL_CLASS, STATUS, CREATION_DATE, LAST_UPDATED_DATE, SCENES
) VALUES (
  'seed_transform_01', '时间戳统一转换构件',
  '自动识别多种时间格式（Unix 毫秒/秒、ISO 8601、中文 yyyy年MM月dd日），统一转为 TIMESTAMP；可同时输出 UTC+8 与 UTC 两个版本。',
  'transform-timestamp-1.2.0.jar', '/data/rules/transform-timestamp-1.2.0.jar', 0, 1,
  'com.hkbdst.rule.transform.TimestampNormalizeTransform', '20',
  TO_CHAR(SYSDATE,'YYYY-MM-DD HH24:MI:SS'), TO_CHAR(SYSDATE,'YYYY-MM-DD HH24:MI:SS'),
  'transform'
);
INSERT INTO BDST_CLEAN_RULE (
  RULE_ID, RULE_NAME, DESCRIPTION, JAR_NAME, JAR_PATH, JAR_SIZE, VERSION,
  IMPL_CLASS, STATUS, CREATION_DATE, LAST_UPDATED_DATE, SCENES
) VALUES (
  'seed_transform_02', '枚举编码映射构件',
  '按映射表（支持 INI / JSON / Excel）将源字段值映射为标准编码；适合机型代号、部门编码、行政区划编码的主数据统一。',
  'transform-enum-map-1.0.1.jar', '/data/rules/transform-enum-map-1.0.1.jar', 0, 1,
  'com.hkbdst.rule.transform.EnumMappingTransform', '20',
  TO_CHAR(SYSDATE,'YYYY-MM-DD HH24:MI:SS'), TO_CHAR(SYSDATE,'YYYY-MM-DD HH24:MI:SS'),
  'transform'
);

-- ======= 异常检测（anomaly） =======
INSERT INTO BDST_CLEAN_RULE (
  RULE_ID, RULE_NAME, DESCRIPTION, JAR_NAME, JAR_PATH, JAR_SIZE, VERSION,
  IMPL_CLASS, STATUS, CREATION_DATE, LAST_UPDATED_DATE, SCENES
) VALUES (
  'seed_anomaly_01', '3σ 离群点检测构件',
  '对指定数值字段做 3 西格玛统计离群点检测；支持按业务分组（如 flight_no / device_sn）独立计算均值与标准差；标记异常记录并可写入异常字段。',
  'anomaly-3sigma-1.0.0.jar', '/data/rules/anomaly-3sigma-1.0.0.jar', 0, 1,
  'com.hkbdst.rule.anomaly.Sigma3OutlierDetect', '20',
  TO_CHAR(SYSDATE,'YYYY-MM-DD HH24:MI:SS'), TO_CHAR(SYSDATE,'YYYY-MM-DD HH24:MI:SS'),
  'anomaly'
);
INSERT INTO BDST_CLEAN_RULE (
  RULE_ID, RULE_NAME, DESCRIPTION, JAR_NAME, JAR_PATH, JAR_SIZE, VERSION,
  IMPL_CLASS, STATUS, CREATION_DATE, LAST_UPDATED_DATE, SCENES
) VALUES (
  'seed_anomaly_02', '关键字段缺失检测构件',
  '检测指定必填字段的 NULL / 空串 / 非法占位符（如 -1, 9999, 未知）；支持记录级判定（任一缺失则整条判异常）与字段级判定（记录每个字段的异常状态）。',
  'anomaly-nullcheck-1.1.2.jar', '/data/rules/anomaly-nullcheck-1.1.2.jar', 0, 1,
  'com.hkbdst.rule.anomaly.RequiredFieldNullCheck', '20',
  TO_CHAR(SYSDATE,'YYYY-MM-DD HH24:MI:SS'), TO_CHAR(SYSDATE,'YYYY-MM-DD HH24:MI:SS'),
  'anomaly'
);

COMMIT;
