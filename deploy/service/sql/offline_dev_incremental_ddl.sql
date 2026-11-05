-- ============================================================================
-- 离线开发（OfflineDevelopment）后端落地所需的增量 DDL
-- 对应 docs/离线开发-后端服务设计.md 的附录 A.4 / A.5
--
-- 执行库：系统主库 hkbdst_db（deploy/service/src/main/resources/application-dev.yml
--         → hearken.database.default → jdbc:dm://172.18.1.121:30536/hkbdst_db）
-- 数据库：达梦 DM8（下面用的是 DM 语法，不是 MySQL 语法）
--
-- 【已核对】2026/10/12 对线上库做过只读探测 + 机器比对：
--   - bdst_dev_project / catalog / task / flow_edge / task_dep / submit /
--     flow_run / node_run 共 8 张表均已存在；
--   - 把本模块 64 个 .dix 映射里的列引用与线上真实列逐条比对
--     （495 处限定列 + 193 处未限定列），只发现 1 处缺失，就是下面第 1 条。
--   → 也就是说：**真正必须执行的只有第 1 条**，第 2 条只是改注释，第 3、4 条不需要做。
--
-- 【已执行】2026/10/12 第 1 条已在本库执行完毕并自检通过（列 + 注释都在，列数 17→18）。
--   其余各段要么是 [#可选]，要么是 [#不需要]，无需再动；重跑第 1 条只会报“列已存在”。
--
-- 【待执行】第 6 条是新增表 bdst_dev_flow_layout（流程画布出入口节点坐标），见文末。
--   未建表时保存流程不会失败（构件记 warn 后跳过这一项），只是开始 / 结束节点位置不持久化。
-- ============================================================================


-- ============================================================================
-- 1) 【必须】节点执行目标库：bdst_dev_task.target_connect_id
-- ============================================================================
-- 为什么必须：selectTaskByCatalogId / selectFlowNodesWithTask / selectSubmitById
--   三条查询已经引用 t.target_connect_id，列不存在的报错出现在「节点详情、流程编排
--   加载、提交详情」这些主路径上，不会静默降级。
-- 语义：为空或 'default' → 回落系统主库；非空 → 按 db_config_connect.connect_id
--   解析目标数据源（与数据导入、快速采集同一套口径）。
--
-- 换库 / 重建库后，先跑这行确认是否真的缺（返回 0 行 = 缺，需要执行下面的 ALTER）：
--   SELECT COLUMN_NAME FROM ALL_TAB_COLUMNS
--    WHERE TABLE_NAME = 'BDST_DEV_TASK' AND COLUMN_NAME = 'TARGET_CONNECT_ID';
--
-- 达梦没有 MySQL 的 ADD COLUMN IF NOT EXISTS / AFTER，直接执行即可。
-- 重复执行是安全的：已实测会报 code=-2116「列[target_connect_id]已存在」并回滚，
-- 列数仍为 18、列定义不变（既不静默忽略也不产生第二列）：
ALTER TABLE bdst_dev_task ADD COLUMN target_connect_id VARCHAR(64);

COMMENT ON COLUMN bdst_dev_task.target_connect_id IS '执行目标库连接ID：db_config_connect.connect_id，空或 default 表示系统主库';

-- 回滚（如需）：
--   ALTER TABLE bdst_dev_task DROP COLUMN target_connect_id;


-- ============================================================================
-- 2) 【可选，仅注释】运行状态补第 5 个取值 skipped
-- ============================================================================
-- 「上游失败 → 下游节点跳过」需要与 failed 区分，否则页面上分不清「没跑」和「跑挂了」。
-- 代码里 skipped 已经是普通字符串，不加注释也照常工作、照常显示，
-- 只是用工具看表结构的人看不出这个取值。DM 用 COMMENT ON COLUMN，不要用 MODIFY。
COMMENT ON COLUMN bdst_dev_flow_run.run_state IS '执行状态：waiting running success failed skipped';
COMMENT ON COLUMN bdst_dev_node_run.run_state IS '执行状态：waiting running success failed skipped';


-- ============================================================================
-- 3) 【不需要】索引
-- ============================================================================
-- 现有索引够用，无需新增：
--   - 调度扫描：bdst_dev_task.idx_dev_task_release(release_state)；
--   - 目录树：bdst_dev_catalog.idx_dev_catalog_project(project_id, parent_id, node_order)；
--   - 监控页按实例查节点：bdst_dev_node_run.uk_dev_node_run(run_id, node_id) 前缀即 run_id。


-- ============================================================================
-- 4) 【不需要】姓名列
-- ============================================================================
-- bdst_dev_project.owner_name / bdst_dev_catalog.owner_name /
-- bdst_dev_submit.submit_user_name / bdst_dev_submit.auditor_name
-- 线上这三类列已经存在，而后端代码一律只写 *_id（姓名由 ts_user 实时 join/回填），
-- 所以它们留着既不影响功能也不落冗余数据，本次不动，别执行 DROP。


-- ============================================================================
-- 5) 【可选】历史 running 实例清理
-- ============================================================================
-- 正常情况下不需要：应用启动时 DevFlowStartupRecovery 会把「start_time 早于本次启动」
-- 的 running 实例自动置失败。这一段只给「不想等下次启动」或「手工对账」用。
--
-- UPDATE bdst_dev_flow_run
--    SET run_state = 'failed', end_time = now(), duration_sec = 0
--  WHERE run_state = 'running';
-- UPDATE bdst_dev_node_run
--    SET run_state = 'failed',
--        error_code = 'PROCESS_RESTARTED',
--        error_msg = '应用重启导致本次执行中断，节点未完成；可在监控页重跑该时次',
--        end_time = now(), duration_sec = 0
--  WHERE run_state = 'running';


-- ============================================================================
-- 6) 【必须，新增表】流程画布布局 bdst_dev_flow_layout
-- ============================================================================
-- 用途：start / end 是画布保留节点，不进 bdst_dev_flow_node；把它们的画布中心坐标
--   随流程存一行，用户拖动出入口后保存 / 刷新 / 换浏览器都能还原。
-- 完整语句（含表 / 列注释）见同目录 offline_dev_flow_layout_ddl.sql，这里给出等价正文；
-- 重复执行会报“对象已存在”，不会破坏数据。
--
-- CREATE TABLE bdst_dev_flow_layout (
--     flow_id     VARCHAR(64) NOT NULL,
--     start_pos_x INT,
--     start_pos_y INT,
--     end_pos_x   INT,
--     end_pos_y   INT,
--     update_date DATETIME,
--     CONSTRAINT pk_dev_flow_layout PRIMARY KEY (flow_id)
-- );
-- COMMENT ON TABLE bdst_dev_flow_layout IS '离线开发-流程画布布局（出入口节点坐标）';
-- COMMENT ON COLUMN bdst_dev_flow_layout.flow_id IS '作业流程ID（bdst_dev_catalog.catalog_id，node_type=flow）';
-- COMMENT ON COLUMN bdst_dev_flow_layout.start_pos_x IS '开始节点在流程画布上的中心点 X 坐标（为空按默认位置兜底）';
-- COMMENT ON COLUMN bdst_dev_flow_layout.start_pos_y IS '开始节点在流程画布上的中心点 Y 坐标（为空按默认位置兜底）';
-- COMMENT ON COLUMN bdst_dev_flow_layout.end_pos_x IS '结束节点在流程画布上的中心点 X 坐标（为空按默认位置兜底）';
-- COMMENT ON COLUMN bdst_dev_flow_layout.end_pos_y IS '结束节点在流程画布上的中心点 Y 坐标（为空按默认位置兜底）';
-- COMMENT ON COLUMN bdst_dev_flow_layout.update_date IS '最后保存时间';
--
-- 建表后自检（应返回 1 行）：
-- SELECT COLUMN_NAME FROM ALL_TAB_COLUMNS WHERE TABLE_NAME = 'BDST_DEV_FLOW_LAYOUT';


-- ============================================================================
-- 执行后的自检（都应返回 1 行）
-- ============================================================================
-- SELECT COLUMN_NAME, DATA_TYPE, DATA_LENGTH FROM ALL_TAB_COLUMNS
--  WHERE TABLE_NAME = 'BDST_DEV_TASK' AND COLUMN_NAME = 'TARGET_CONNECT_ID';
-- SELECT COLUMN_NAME, COMMENTS FROM ALL_COL_COMMENTS
--  WHERE TABLE_NAME IN ('BDST_DEV_FLOW_RUN','BDST_DEV_NODE_RUN') AND COLUMN_NAME = 'RUN_STATE';
