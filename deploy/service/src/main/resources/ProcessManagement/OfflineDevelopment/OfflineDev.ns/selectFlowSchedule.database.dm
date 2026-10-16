<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectFlowSchedule" description="" >
        <![CDATA[
            ## 数据映射文件(database)：流程级调度配置（cron / cycle 落在流程自己的 bdst_dev_catalog 行）
            ## 只取流程行（node_type='flow'）：节点级调度在 bdst_dev_task，不要混用
            SELECT
                c.catalog_id,
                c.project_id,
                c.node_type,
                c.node_name,
                c.owner_id,
                c.memo,
                c.cycle,
                c.cron
            FROM bdst_dev_catalog c
            WHERE c.catalog_id = :catalog_id
              AND c.node_type = 'flow'
              AND c.node_state = '10'
            
        ]]>
    </database>
</sqlMap>