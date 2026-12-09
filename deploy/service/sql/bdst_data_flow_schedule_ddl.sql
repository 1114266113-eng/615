-- BDST_DATA_FLOW 增量 DDL：增加定时调度字段
-- 复用 offline_dev_flow_schedule_ddl.sql 的 cycle/cron 命名风格

-- 1) 定时调度周期（复用 offline_dev 同套取值 minute/hour/day/week/month/custom）
ALTER TABLE BDST_DATA_FLOW ADD COLUMN cycle VARCHAR(20);

COMMENT ON COLUMN BDST_DATA_FLOW.cycle IS '流程级调度周期：minute/hour/day/week/month/custom';

-- 2) Cron 表达式（Quartz 风格 6 段，空=未配置定时）
ALTER TABLE BDST_DATA_FLOW ADD COLUMN cron VARCHAR(200);

COMMENT ON COLUMN BDST_DATA_FLOW.cron IS '流程级 cron 表达式（石英 6 段），空表示未配置定时';

-- 3) 定时任务并发策略（可选：串行跳过 / 忽略 / 立即重入）
ALTER TABLE BDST_DATA_FLOW ADD COLUMN concurrency VARCHAR(20);

COMMENT ON COLUMN BDST_DATA_FLOW.concurrency IS '定时任务并发策略：sequential/ignore/run_now';

-- 4) 超时分钟
ALTER TABLE BDST_DATA_FLOW ADD COLUMN timeout_min INTEGER DEFAULT 30;

COMMENT ON COLUMN BDST_DATA_FLOW.timeout_min IS '单次运行超时分钟';

-- 5) 重试次数
ALTER TABLE BDST_DATA_FLOW ADD COLUMN retry_count INTEGER DEFAULT 2;

COMMENT ON COLUMN BDST_DATA_FLOW.retry_count IS '失败后重试次数';

COMMIT;
