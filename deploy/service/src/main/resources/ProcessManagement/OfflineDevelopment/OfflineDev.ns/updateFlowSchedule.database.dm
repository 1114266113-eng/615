<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="updateFlowSchedule" description="" >
        <![CDATA[
            ## 数据映射文件(database)：保存流程级调度（写流程自己的 bdst_dev_catalog 行；传空串 = 清空）
            UPDATE bdst_dev_catalog
            SET
                cycle                = #if ($P.cycle && $P.cycle != '') :cycle #else NULL #end,
                cron                 = #if ($P.cron && $P.cron != '') :cron #else NULL #end,
                last_updated_user_id = '$S.account',
                last_updated_date    = now()
            WHERE catalog_id = :catalog_id
              AND node_type = 'flow'
              AND node_state = '10'
            
        ]]>
    </database>
</sqlMap>
