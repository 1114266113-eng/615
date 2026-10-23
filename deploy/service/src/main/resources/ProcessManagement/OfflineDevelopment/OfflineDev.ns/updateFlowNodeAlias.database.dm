<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="updateFlowNodeAlias" description="" >
        <![CDATA[
            ## 数据映射文件(database)：更新流程内节点别名
            UPDATE bdst_dev_flow_node
            SET node_alias = :node_alias
            WHERE flow_id = :flow_id
              AND catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>