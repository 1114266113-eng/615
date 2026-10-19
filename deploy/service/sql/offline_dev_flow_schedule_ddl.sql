-- ============================================================================
-- 离线开发：流程级定时调度所需的增量 DDL
-- 对应 docs/离线开发-后端服务设计.md 的「审核页 · 设置定时任务」（本次新增能力）
--
-- 背景：节点级调度把 cron 落在 bdst_dev_task 的节点行，调度单位是「节点 cron → 触发所属流程」。
--   本次新增「流程级调度」：在审核页点击流程的调度标签，为流程本身配置 cron，
--   该 cron 落在流程自己的 bdst_dev_catalog 行（node_type='flow'）上，调度器直接按流程触发。
--   两者互斥（一个流程只能有一个调度入口），由 DevFlowScheduleComponent / DevTaskSaveComponent 校验。
--
-- 执行库：系统主库 hkbdst_db（deploy/service/src/main/resources/application-dev.yml
--         → hearken.database.default）
-- 数据库：达梦 DM8（下面用的是 DM 语法，不是 MySQL 语法）
--
-- 【必须先执行再上线】本模块的 OfflineDev.selectFlowSchedule / updateFlowSchedule /
--   selectSchedulableTasks / OfflineSubmit.selectReviewTree 已引用 c.cycle / c.cron，
--   列不存在时这些查询会直接报错（不会静默降级）。
--
-- 执行前确认是否已存在（返回 0 行 = 缺，需要执行下面的 ALTER）：
--   SELECT COLUMN_NAME FROM ALL_TAB_COLUMNS
--    WHERE TABLE_NAME = 'BDST_DEV_CATALOG' AND COLUMN_NAME IN ('CYCLE','CRON');
--
-- DM 没有 ADD COLUMN IF NOT EXISTS，重复执行第 1/2 条会报 code=-2116「列已存在」并回滚，
-- 是安全的（不会静默忽略、也不会产生第二列）。
-- ============================================================================

-- 1) 流程级调度周期：与 bdst_dev_task.cycle 同一套取值（minute/hour/day/week/month），
--    只在 node_type='flow' 的行上有值，用于定时运行时算「严格时次」run_batch。
ALTER TABLE bdst_dev_catalog ADD COLUMN cycle VARCHAR(20);

COMMENT ON COLUMN bdst_dev_catalog.cycle IS '流程级调度周期（仅流程行）：minute/hour/day/week/month';

-- 2) 流程级 cron 表达式（Quartz 风格 6 段，秒位固定 0），空 = 未配置流程级调度。
ALTER TABLE bdst_dev_catalog ADD COLUMN cron VARCHAR(200);

COMMENT ON COLUMN bdst_dev_catalog.cron IS '流程级 cron 表达式（仅流程行），空表示未配置流程级调度';

-- 回滚（如需）：
--   ALTER TABLE bdst_dev_catalog DROP COLUMN cycle;
--   ALTER TABLE bdst_dev_catalog DROP COLUMN cron;
