<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="deleteFlowNodesByFlow" description="" >
        <![CDATA[
            ## 数据映射文件(database)：删除某流程下的所有节点关联（删除流程时调用）
            DELETE FROM bdst_dev_flow_node
            WHERE flow_id = :flow_id
            
        ]]>
    </database>
</sqlMap>