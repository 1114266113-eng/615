<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="deleteFlowEdges" description="" >
        <![CDATA[
            ## 数据映射文件(database)：清空流程连线（保存 DAG 为整流程重建语义）
            DELETE FROM bdst_dev_flow_edge WHERE flow_id = :flow_id
            
        ]]>
    </database>
</sqlMap>