<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectFlowOwnedNodes" description="" >
        <![CDATA[
            ## 数据映射文件(database)：作业流程归属的全部节点（画布成员 + 已从画布移除但仍在流程目录下的节点）
            ## 保存流程图时用它做「归属校验 / 同名复用 / 识别已从画布移除的节点」：
            ## 已从画布移除的节点会保留下来（清掉坐标），所以这类节点必须能被查到，否则保存会把它当不存在而报错
            SELECT
                c.catalog_id,
                c.parent_id,
                c.project_id,
                c.node_type,
                c.node_name,
                c.node_order,
                c.pos_x,
                c.pos_y,
                c.flow_id,
                t.task_id,
                t.release_state
            FROM bdst_dev_catalog c
            LEFT JOIN bdst_dev_task t ON t.catalog_id = c.catalog_id
            WHERE c.flow_id = :flow_id
              AND c.node_state = '10'
            ORDER BY c.node_order ASC, c.node_name ASC
            
        ]]>
    </database>
</sqlMap>