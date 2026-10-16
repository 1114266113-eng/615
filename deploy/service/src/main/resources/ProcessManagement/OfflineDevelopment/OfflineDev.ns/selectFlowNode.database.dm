<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectFlowNode" description="" >
        <![CDATA[
            ## 数据映射文件(database)：查询流程中单个节点的关联与画布坐标
            SELECT
                fn.flow_id,
                fn.catalog_id,
                fn.pos_x,
                fn.pos_y,
                fn.node_order,
                fn.creation_date
            FROM bdst_dev_flow_node fn
            WHERE fn.flow_id = :flow_id
              AND fn.catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>