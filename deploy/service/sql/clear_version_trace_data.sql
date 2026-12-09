-- ============================================================================
-- 清空「多维度建模版本管理」「数据清洗效果追踪」以及「智能洞察分析/决策建议与优化」数据
-- 数据库：达梦 DM8，库 hkbdst_db
--
-- 数据来源说明：
--   1. 版本管理   BDST_TABLE_VERSION / BDST_TABLE_VERSION_CHANGE
--      由多维度建模中发布表、字段新增/删除、生成版本快照等操作生成。
--   2. 变更管理   BDST_TABLE_OPERATION_LOG
--      由建表、删表、发布、撤回等表操作生成。
--   3. 效果追踪   BDST_DEDUP_TRACE_RUN / BDST_DEDUP_TRACE_REMOVED / BDST_TRANSFORM_TRACE_CHANGED
--      由去重、复杂规则、大模型、格式转换、异常检测规则执行完成后生成。
--   4. 智能洞察   BDST_INSIGHT_TASK
--      任务由页面新建，结果在点击「重跑/重新运行」后由后端实时计算写回。
--   5. 决策建议   BDST_DECISION_RECORD / BDST_ALERT_EVENT
--      由应用结果页「查看建议」、智能洞察「推送决策」、阈值预警「生成建议单」生成。
--
-- 执行前请先备份数据库；执行后刷新对应页面即可看到列表为空。
-- 注意：
--   1) 本脚本只清空业务元数据，不删除 hkbdst_ods 中的清洗结果表和快照物理表。
--   2) 后端重启时若洞察/决策/预警表为空，会自动回填初始化示例数据；
--      如需保持清空状态，请在重启后再执行一次本脚本。
-- ============================================================================

-- 1. 版本管理：变更明细（子表）
DELETE FROM BDST_TABLE_VERSION_CHANGE;

-- 2. 版本管理：版本记录
DELETE FROM BDST_TABLE_VERSION;

-- 3. 变更管理：表操作日志
DELETE FROM BDST_TABLE_OPERATION_LOG;

-- 4. 转换效果追踪：字段变更明细（子表）
DELETE FROM BDST_TRANSFORM_TRACE_CHANGED;

-- 5. 去重/复杂规则效果追踪：被移除行明细（子表）
DELETE FROM BDST_DEDUP_TRACE_REMOVED;

-- 6. 效果追踪：执行汇总（去重、复杂规则、大模型、格式转换、异常检测共用）
DELETE FROM BDST_DEDUP_TRACE_RUN;

-- 7. 决策建议：阈值预警与建议台账
DELETE FROM BDST_ALERT_EVENT;
DELETE FROM BDST_DECISION_RECORD;

-- 8. 智能洞察分析任务
DELETE FROM BDST_INSIGHT_TASK;

COMMIT;
