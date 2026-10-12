<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="insertEdge" description="" >
        <![CDATA[
            ## 数据映射文件(database)：新增连线（批量：List<Map> 逐条执行，edge_id 由构件生成）
            INSERT INTO bdst_dev_flow_edge (
                edge_id,
                flow_id,
                from_node_id,
                to_node_id,
                creation_date
            ) VALUES (
                :edge_id,
                :flow_id,
                :from_node_id,
                :to_node_id,
                now()
            )
            
        ]]>
    </database>
</sqlMap>