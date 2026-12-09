-- 算法类历史规则（rule_ana_*）归入异常检测场景：
-- 之前 SCENES 为空会被前端匹配到所有分组（含数据去重），导致异常检测画布构件库混入去重规则、
-- 去重画布又混入算法规则。此处把算法规则固定到 anomaly 场景，恢复异常检测原有规则库。
UPDATE BDST_CLEAN_RULE SET SCENES = 'anomaly' WHERE RULE_ID LIKE 'rule_ana_%' AND (SCENES IS NULL OR SCENES = '');
COMMIT;
