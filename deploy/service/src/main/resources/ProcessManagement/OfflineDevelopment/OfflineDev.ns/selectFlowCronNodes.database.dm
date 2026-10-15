<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectFlowCronNodes" description="" >
        <![CDATA[
            ## 数据映射文件(database)：同流程已配 cron 的节点（一流程一个调度入口校验）
            ## 同流程口径 = flow_id 是本流程 且已放到画布上（pos_x 非空），与 selectFlowNodes 一致
            SELECT
                t.task_id,
                t.catalog_id,
                t.node_type,
                t.cron,
                t.release_state,
                c.node_name
            FROM bdst_dev_task t
            INNER JOIN bdst_dev_catalog c ON c.catalog_id = t.catalog_id
            WHERE c.flow_id = :flow_id
              AND c.pos_x IS NOT NULL
              AND c.node_state = '10'
              AND t.cron IS NOT NULL
              AND t.cron <> ''
            #if ($P.task_id && $P.task_id != '')
              AND t.task_id <> :task_id
            #end
            ORDER BY t.task_id ASC
            
        ]]>
    </database>
</sqlMap>