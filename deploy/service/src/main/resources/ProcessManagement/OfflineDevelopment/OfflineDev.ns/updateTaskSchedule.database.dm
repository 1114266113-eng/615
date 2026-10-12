<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="updateTaskSchedule" description="" >
        <![CDATA[
            ## 数据映射文件(database)：保存调度配置（各字段由构件补齐现值后整行写入）
            UPDATE bdst_dev_task
            SET
                cycle                = :cycle,
                cron                 = :cron,
                retry_times          = :retry_times,
                retry_interval       = :retry_interval,
                timeout_value        = :timeout_value,
                timeout_unit         = :timeout_unit,
                resource_group       = :resource_group,
                target_connect_id    = :target_connect_id,
                last_updated_user_id = '$S.account',
                last_updated_date    = now()
            WHERE catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>