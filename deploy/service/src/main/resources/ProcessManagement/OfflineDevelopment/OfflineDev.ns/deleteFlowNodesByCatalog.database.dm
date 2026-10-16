<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="deleteFlowNodesByCatalog" description="" >
        <![CDATA[
            ## 数据映射文件(database)：删除某节点在所有流程下的关联（彻底删除节点时调用）
            DELETE FROM bdst_dev_flow_node
            WHERE catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>