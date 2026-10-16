<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="clearFlowNodePos" description="" >
        <![CDATA[
            ## 数据映射文件(database)：清空节点在流程画布上的坐标（从画布摘下但保留归属）
            UPDATE bdst_dev_flow_node
            SET
                pos_x = NULL,
                pos_y = NULL
            WHERE flow_id    = :flow_id
              AND catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>