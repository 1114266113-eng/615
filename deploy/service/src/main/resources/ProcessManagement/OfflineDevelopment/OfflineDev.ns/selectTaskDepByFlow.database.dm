<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectTaskDepByFlow" description="" >
        <![CDATA[
            ## 数据映射文件(database)：流程内所有节点的上游依赖（执行器装图兜底用）
            ## 口径同画布：只取本流程画布上（flow_id 是本流程且 pos_x 非空）的节点的依赖
            SELECT
                d.task_id,
                d.up_task_id
            FROM bdst_dev_task_dep d
            INNER JOIN bdst_dev_flow_node fn ON fn.catalog_id = d.task_id
            INNER JOIN bdst_dev_catalog c ON c.catalog_id = fn.catalog_id
            WHERE fn.flow_id = :flow_id
              AND fn.pos_x IS NOT NULL
              AND c.node_state = '10'
            
        ]]>
    </database>
</sqlMap>