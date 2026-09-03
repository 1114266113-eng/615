<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="selectRunningInstance" description="" >
        <![CDATA[
            ## 数据映射文件(database)，并发检查：某任务是否已有未结束的实例
            ## 心跳条件不能省：若只按 status 判断，僵尸实例（进程被 kill 残留的 status='1'）
            ## 会永久占用该任务，导致重启前无法再次提交。加上心跳条件后，
            ## 超时实例不再阻塞新提交，同时它在列表/统计里已被归入「异常」，口径自洽。
            SELECT
              instance_id,
              clean_task_id,
              status,
              heartbeat_time,
              creation_date
            FROM
              bdst_clean_task_instance
            WHERE
              clean_task_id = :clean_task_id
              AND status IN ('0', '1')
              AND COALESCE(heartbeat_time, creation_date) >= DATE_SUB(NOW(), INTERVAL 5 MINUTE)
            ORDER BY creation_date DESC
            LIMIT 1
            
        ]]>
    </database>
</sqlMap>
