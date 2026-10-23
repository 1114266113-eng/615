<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="deleteNodeOutput" description="" >
        <![CDATA[
            ## 数据映射文件(database)：删除节点输出记录
            DELETE FROM bdst_dev_node_output
            WHERE output_id = :output_id
            
        ]]>
    </database>
</sqlMap>