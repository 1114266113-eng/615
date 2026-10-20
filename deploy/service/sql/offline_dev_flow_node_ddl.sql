-- ============================================================================
-- 离线开发：目录节点支持「同时属于多个流程画布」关联表 DDL 与存量迁移
-- ============================================================================

CREATE TABLE bdst_dev_flow_node (
    flow_id       VARCHAR(64) NOT NULL,
    catalog_id    VARCHAR(64) NOT NULL,
    pos_x         INT,
    pos_y         INT,
    node_order    INT DEFAULT 0,
    creation_date DATETIME,
    CONSTRAINT pk_dev_flow_node PRIMARY KEY (flow_id, catalog_id)
);

COMMENT ON TABLE bdst_dev_flow_node IS '离线开发-流程与节点关联表（多对多引用与各流程独立坐标）';
COMMENT ON COLUMN bdst_dev_flow_node.flow_id IS '作业流程ID（bdst_dev_catalog.catalog_id，node_type=flow）';
COMMENT ON COLUMN bdst_dev_flow_node.catalog_id IS '离线开发节点ID（bdst_dev_catalog.catalog_id，node_type=node）';
COMMENT ON COLUMN bdst_dev_flow_node.pos_x IS '节点在对应流程画布上的中心点 X 坐标（为空表示被该流程引用但尚未落位到画布）';
COMMENT ON COLUMN bdst_dev_flow_node.pos_y IS '节点在对应流程画布上的中心点 Y 坐标（为空表示被该流程引用但尚未落位到画布）';
COMMENT ON COLUMN bdst_dev_flow_node.node_order IS '节点在流程画布上的排序';
COMMENT ON COLUMN bdst_dev_flow_node.creation_date IS '创建/关联时间';

CREATE INDEX idx_dev_flow_node_catalog ON bdst_dev_flow_node (catalog_id);

-- ----------------------------------------------------------------------------
-- 存量数据迁移：
-- 1) 旧归属行：c.flow_id 非空
-- ----------------------------------------------------------------------------
INSERT INTO bdst_dev_flow_node (flow_id, catalog_id, pos_x, pos_y, node_order, creation_date)
SELECT c.flow_id, c.catalog_id, c.pos_x, c.pos_y, c.node_order, now()
FROM bdst_dev_catalog c
WHERE c.flow_id IS NOT NULL AND c.flow_id <> ''
  AND NOT EXISTS (
    SELECT 1 FROM bdst_dev_flow_node fn
    WHERE fn.flow_id = c.flow_id AND fn.catalog_id = c.catalog_id
  );

-- ----------------------------------------------------------------------------
-- 2) 挂在流程目录下、但旧 flow_id 为空的历史行（补「已引用、未落位」关联行）
-- ----------------------------------------------------------------------------
INSERT INTO bdst_dev_flow_node (flow_id, catalog_id, pos_x, pos_y, node_order, creation_date)
SELECT c.parent_id AS flow_id, c.catalog_id, c.pos_x, c.pos_y, c.node_order, now()
FROM bdst_dev_catalog c
JOIN bdst_dev_catalog f ON f.catalog_id = c.parent_id AND f.node_type = 'flow'
WHERE (c.flow_id IS NULL OR c.flow_id = '')
  AND NOT EXISTS (
    SELECT 1 FROM bdst_dev_flow_node fn
    WHERE fn.flow_id = c.parent_id AND fn.catalog_id = c.catalog_id
  );
