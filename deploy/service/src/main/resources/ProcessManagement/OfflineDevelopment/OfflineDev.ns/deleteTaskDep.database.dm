<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="deleteTaskDep" description="" >
        <![CDATA[
            ## 数据映射文件(database)：清空节点的上游依赖（保存依赖为整组重建语义）
            DELETE FROM bdst_dev_task_dep WHERE task_id = :task_id
            
        ]]>
    </database>
</sqlMap>