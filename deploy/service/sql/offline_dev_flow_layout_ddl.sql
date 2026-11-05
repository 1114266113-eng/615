-- ============================================================================
-- 离线开发：流程画布出入口（开始 / 结束）节点坐标
--
-- start / end 是画布上的保留节点，只作为流程出入口锚点，不进入 bdst_dev_flow_node
-- （设计文档 Q8）。为了让用户拖动后的出入口位置在保存 / 刷新 / 换浏览器后保持不变，
-- 把这两个节点的坐标随流程记录在本表（每条流程一行）。
-- ============================================================================

CREATE TABLE bdst_dev_flow_layout (
    flow_id     VARCHAR(64) NOT NULL,
    start_pos_x INT,
    start_pos_y INT,
    end_pos_x   INT,
    end_pos_y   INT,
    update_date DATETIME,
    CONSTRAINT pk_dev_flow_layout PRIMARY KEY (flow_id)
);

COMMENT ON TABLE bdst_dev_flow_layout IS '离线开发-流程画布布局（出入口节点坐标）';
COMMENT ON COLUMN bdst_dev_flow_layout.flow_id IS '作业流程ID（bdst_dev_catalog.catalog_id，node_type=flow）';
COMMENT ON COLUMN bdst_dev_flow_layout.start_pos_x IS '开始节点在流程画布上的中心点 X 坐标（为空表示从未拖动过，画布按默认位置兜底）';
COMMENT ON COLUMN bdst_dev_flow_layout.start_pos_y IS '开始节点在流程画布上的中心点 Y 坐标（为空表示从未拖动过，画布按默认位置兜底）';
COMMENT ON COLUMN bdst_dev_flow_layout.end_pos_x IS '结束节点在流程画布上的中心点 X 坐标（为空表示从未拖动过，画布按默认位置兜底）';
COMMENT ON COLUMN bdst_dev_flow_layout.end_pos_y IS '结束节点在流程画布上的中心点 Y 坐标（为空表示从未拖动过，画布按默认位置兜底）';
COMMENT ON COLUMN bdst_dev_flow_layout.update_date IS '最后保存时间';
