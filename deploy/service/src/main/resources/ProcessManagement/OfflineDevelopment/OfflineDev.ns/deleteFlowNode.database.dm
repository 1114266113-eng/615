<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="deleteFlowNode" description="" >
        <![CDATA[
            ## 数据映射文件(database)：删除流程与节点的关联（解除引用）
            DELETE FROM bdst_dev_flow_node
            WHERE flow_id    = :flow_id
              AND catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>