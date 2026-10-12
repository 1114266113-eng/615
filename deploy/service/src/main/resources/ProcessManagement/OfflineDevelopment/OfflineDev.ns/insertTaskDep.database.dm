<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="insertTaskDep" description="" >
        <![CDATA[
            ## 数据映射文件(database)：新增上游依赖（批量：List<Map> 逐条执行，dep_id 由构件生成）
            INSERT INTO bdst_dev_task_dep (
                dep_id,
                task_id,
                up_task_id,
                creation_date
            ) VALUES (
                :dep_id,
                :task_id,
                :up_task_id,
                now()
            )
            
        ]]>
    </database>
</sqlMap>