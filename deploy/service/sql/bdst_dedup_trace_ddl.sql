-- 数据清洗执行追踪表（库 hkbdst_db）
-- 每次清洗/去重执行成功一条，记录本次执行的输入/输出/移除行数与清洗结果快照
CREATE TABLE BDST_DEDUP_TRACE_RUN (
  RUN_ID           VARCHAR(64)   NOT NULL,
  FLOW_ID          VARCHAR(64),
  FLOW_NAME        VARCHAR(200),
  TRACE_TYPE       VARCHAR(20),            -- dedup=按规则去重 / rule=复杂规则 / llm=大模型
  SOURCE_TABLE     VARCHAR(200),           -- 源表（物理表名）
  CLEAN_TABLE      VARCHAR(200),           -- 本次清洗结果表
  CLEAN_SNAPSHOT   VARCHAR(200),           -- 本次结果快照表（历史回看用）
  SNAPSHOT_DS      VARCHAR(32),            -- 快照所在数据源
  SNAPSHOT_DB_TYPE VARCHAR(20),            -- 快照所在库类型（dm8/mysql）
  ID_COLUMN        VARCHAR(128),           -- 行标识列（无则为空，无法展示被移除明细）
  DEDUP_STRATEGY   VARCHAR(20),
  DEDUP_FIELDS     VARCHAR(1000),
  KEEP_STRATEGY    VARCHAR(20),
  INPUT_ROWS       BIGINT,
  OUTPUT_ROWS      BIGINT,
  REMOVED_ROWS     BIGINT,
  GROUP_COUNT      BIGINT,
  CREATED_TIME     VARCHAR(32),
  CONSTRAINT PK_BDST_DEDUP_TRACE_RUN PRIMARY KEY (RUN_ID)
);

-- 被移除行追踪表（库 hkbdst_db）
-- 记录本次执行中每一行被移除的数据及其所属重复组保留行
CREATE TABLE BDST_DEDUP_TRACE_REMOVED (
  RUN_ID  VARCHAR(64)  NOT NULL,
  ROW_ID  VARCHAR(128) NOT NULL,
  KEPT_ID VARCHAR(128),
  CONSTRAINT PK_BDST_DEDUP_TRACE_REMOVED PRIMARY KEY (RUN_ID, ROW_ID)
);

CREATE INDEX IDX_DEDUP_TRACE_REMOVED_GRP ON BDST_DEDUP_TRACE_REMOVED (RUN_ID, KEPT_ID);
