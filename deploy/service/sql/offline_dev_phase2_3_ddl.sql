-- ============================================================================
-- 离线开发：节点间数据传递 二期 / 三期增量 DDL
-- 对应 docs/离线开发-节点数据传递设计.md 第 10 章（二期 script/清理、三期 value/file/schema）
--
-- 数据库：达梦 DM8
-- 前置：offline_dev_node_output_ddl.sql 已执行（一期表与列已存在）
-- 执行顺序：一期脚本 → 本脚本；本脚本只放二期/三期新增项，不能与一期脚本重复，
--          否则新环境按顺序执行时会报「列已存在」。
--
-- 【已执行】2026/10/26 在 dev 库（172.18.1.121:30536/hkbdst_db）执行完毕并自检通过：
--   - bdst_dev_task.output_schema / bdst_dev_node_output.source_sql 均已存在；
--   - 索引 idx_dev_node_output_managed_expire 已创建；
--   - selectTaskByCatalogId（含 t.output_schema）实测返回 1 行。
--   本脚本全部语句幂等（重复执行只会报「列/索引已存在」，不会破坏数据）。
-- ============================================================================

-- 0) 输出来源取值范围扩大（value / inline / file，三期脚本类节点）
COMMENT ON COLUMN bdst_dev_task.output_provider IS '数据来源：engine/script/external/value/inline/file/none';

-- 1) 三期：节点输出 schema 契约（JSON 数组，空表示不校验）
ALTER TABLE bdst_dev_task ADD COLUMN output_schema TEXT NULL;
COMMENT ON COLUMN bdst_dev_task.output_schema IS '输出schema契约：[{"name":"id","type":"BIGINT"}]；空表示不校验';

-- 2) 三期：engine 输出对应的原始查询 SQL（${up.a.result.sql} 子查询内联用）
ALTER TABLE bdst_dev_node_output ADD COLUMN source_sql TEXT NULL;
COMMENT ON COLUMN bdst_dev_node_output.source_sql IS '产出该输出的原始查询SQL（engine/inline 子查询内联用）';

-- 3) 二期：清理任务扫描索引（只清 managed='10'，按过期时间取批）
CREATE INDEX idx_dev_node_output_managed_expire ON bdst_dev_node_output (managed, expire_date);

-- 自检（都应返回 1 行）
-- SELECT COLUMN_NAME, DATA_TYPE FROM ALL_TAB_COLUMNS
--  WHERE TABLE_NAME = 'BDST_DEV_TASK' AND COLUMN_NAME = 'OUTPUT_SCHEMA';
-- SELECT COLUMN_NAME, DATA_TYPE FROM ALL_TAB_COLUMNS
--  WHERE TABLE_NAME = 'BDST_DEV_NODE_OUTPUT' AND COLUMN_NAME = 'SOURCE_SQL';
