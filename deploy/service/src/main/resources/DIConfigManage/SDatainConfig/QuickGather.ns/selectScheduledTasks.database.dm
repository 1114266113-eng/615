<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="QuickGather">
    <database id="selectScheduledTasks" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 查可定时执行的任务（已上线且已配 cron：快速采集 + 普通结构化采集）
            SELECT
              in_db_config_id,
              in_db_config_name,
              cron_expr
            FROM
              bdst_in_db_config
            WHERE
              publish_state = '1'
              AND cron_expr IS NOT NULL
              AND cron_expr <> ''
            
        ]]>
    </database>
</sqlMap>