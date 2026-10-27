-- ============================================================================
-- 离线开发：节点间数据传递（上下游数据流）一期增量 DDL
-- 对应 docs/离线开发-节点数据传递设计.md 第 3 章、第 10 章
--
-- 数据库：达梦 DM8
-- ============================================================================

-- 1) bdst_dev_task 扩展：节点的输出契约
ALTER TABLE bdst_dev_task ADD COLUMN output_mode VARCHAR(10) DEFAULT 'auto';
COMMENT ON COLUMN bdst_dev_task.output_mode IS '交付形态（仅 engine）：auto/inline/table';

ALTER TABLE bdst_dev_task ADD COLUMN output_provider VARCHAR(10) DEFAULT 'engine';
COMMENT ON COLUMN bdst_dev_task.output_provider IS '数据来源：engine/script/external/none';
-- 二期/三期新增取值（value/inline/file）见 offline_dev_phase2_3_ddl.sql

ALTER TABLE bdst_dev_task ADD COLUMN output_statement INT DEFAULT 0;
COMMENT ON COLUMN bdst_dev_task.output_statement IS '取第几条语句的结果集：0=最后一条产生结果集的语句';

ALTER TABLE bdst_dev_task ADD COLUMN output_table VARCHAR(256) NULL;
COMMENT ON COLUMN bdst_dev_task.output_table IS 'external 输出：节点已写入的业务表名';

ALTER TABLE bdst_dev_task ADD COLUMN output_empty_policy VARCHAR(10) DEFAULT 'empty';
COMMENT ON COLUMN bdst_dev_task.output_empty_policy IS '上游 0 行时：empty=下游照常 fail=上游失败';

-- 2) bdst_dev_flow_node 扩展：流程内的节点别名（脚本中用 ${up.<别名>...} 引用）
ALTER TABLE bdst_dev_flow_node ADD COLUMN node_alias VARCHAR(64) NULL;
COMMENT ON COLUMN bdst_dev_flow_node.node_alias IS '流程内节点别名（引用上游用）';

-- 3) bdst_dev_node_run 扩展：节点执行令牌（CAS 防并发与隔离旧尝试）
ALTER TABLE bdst_dev_node_run ADD COLUMN execution_token VARCHAR(64) NULL;
COMMENT ON COLUMN bdst_dev_node_run.execution_token IS '本次执行的令牌（每次置 running 时生成）';

-- 4) 新建节点输出登记表：bdst_dev_node_output
CREATE TABLE bdst_dev_node_output (
    output_id       VARCHAR(64)  NOT NULL,
    run_id          VARCHAR(64)  NOT NULL,
    flow_id         VARCHAR(64)  NOT NULL,
    node_id         VARCHAR(64)  NOT NULL,
    node_alias      VARCHAR(64),
    output_name     VARCHAR(64)  NOT NULL,
    output_kind     VARCHAR(10)  NOT NULL,
    provider        VARCHAR(10)  NOT NULL,
    managed         VARCHAR(2)   DEFAULT '10',
    status          VARCHAR(10)  NOT NULL,
    execution_token VARCHAR(64)  NOT NULL,
    attempt_no      INT          DEFAULT 0,
    connect_id      VARCHAR(64),
    table_name      VARCHAR(256),
    row_count       BIGINT       DEFAULT 0,
    column_json     TEXT,
    inline_json     LONGTEXT,
    error_msg       VARCHAR(1000),
    creation_date   DATETIME,
    expire_date     DATETIME,
    CONSTRAINT pk_dev_node_output PRIMARY KEY (output_id),
    CONSTRAINT uk_dev_node_output UNIQUE (run_id, node_id, output_name, execution_token)
);

COMMENT ON TABLE bdst_dev_node_output IS '离线开发-节点输出（上下游数据传递）';
COMMENT ON COLUMN bdst_dev_node_output.output_id IS '输出记录ID';
COMMENT ON COLUMN bdst_dev_node_output.run_id IS '流程执行实例ID';
COMMENT ON COLUMN bdst_dev_node_output.flow_id IS '流程ID';
COMMENT ON COLUMN bdst_dev_node_output.node_id IS '产出节点ID';
COMMENT ON COLUMN bdst_dev_node_output.node_alias IS '产出节点在流程内的别名（冗余便于展示）';
COMMENT ON COLUMN bdst_dev_node_output.output_name IS '输出名（默认 result）';
COMMENT ON COLUMN bdst_dev_node_output.output_kind IS 'table＝表 inline＝内联JSON';
COMMENT ON COLUMN bdst_dev_node_output.provider IS '数据来源：engine/script/external';
COMMENT ON COLUMN bdst_dev_node_output.managed IS '10＝引擎创建的staging（可清理） 00＝业务表（不清理）';
COMMENT ON COLUMN bdst_dev_node_output.status IS 'creating＝建表中 active＝可用 failed＝失败';
COMMENT ON COLUMN bdst_dev_node_output.execution_token IS '产出它的执行令牌';
COMMENT ON COLUMN bdst_dev_node_output.attempt_no IS '第几次尝试（重试/重跑）';
COMMENT ON COLUMN bdst_dev_node_output.connect_id IS '表所在连接（db_config_connect.connect_id）';
COMMENT ON COLUMN bdst_dev_node_output.table_name IS '表名（staging 带 bdst_stg_ 前缀；external 为业务表名）';
COMMENT ON COLUMN bdst_dev_node_output.row_count IS '结果集行数';
COMMENT ON COLUMN bdst_dev_node_output.column_json IS '列结构 [{name,type,jdbcType}]';
COMMENT ON COLUMN bdst_dev_node_output.inline_json IS '内联数据：对象数组（<=上限时）';
COMMENT ON COLUMN bdst_dev_node_output.error_msg IS '建表/序列化失败原因';
COMMENT ON COLUMN bdst_dev_node_output.creation_date IS '创建时间';
COMMENT ON COLUMN bdst_dev_node_output.expire_date IS '过期时间（清理任务按它删表/删行）';

CREATE INDEX idx_dev_node_output_lookup ON bdst_dev_node_output (run_id, node_id, output_name, status);
CREATE INDEX idx_dev_node_output_expire ON bdst_dev_node_output (expire_date);
