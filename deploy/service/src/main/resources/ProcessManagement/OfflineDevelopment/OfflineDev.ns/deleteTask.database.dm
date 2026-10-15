<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="deleteTask" description="" >
        <![CDATA[
            ## 数据映射文件(database)：物理删节点配置
            DELETE FROM bdst_dev_task WHERE catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>