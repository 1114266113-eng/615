<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="QuickGather">
    <database id="selectScheduledTasks" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 快速采集：查可定时执行的任务（已发布且已配 cron 的快速采集任务）
            SELECT
              in_db_config_id,
              in_db_config_name,
              cron_expr
            FROM
              bdst_in_db_config
            WHERE
              gather_type = '1'
              AND publish_state = '1'
              AND cron_expr IS NOT NULL
              AND cron_expr <> ''
            
        ]]>
    </database>
</sqlMap>