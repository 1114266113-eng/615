<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DevStat">
    <database id="selectTaskRunTrend" description="" >
        <![CDATA[
            ## 数据映射文件(database)：任务执行统计 - 执行明细趋势（最近 30 次执行，按执行时间升序返回给折线图）
            ## 内层先按时间倒序取最近 30 条，外层再升序，保证图表从左到右是时间顺序
            SELECT
                t.run_batch,
                t.node_run_id,
                t.task_id,
                t.task_name,
                t.project_id,
                t.project_name,
                t.run_state,
                t.start_time,
                t.duration_sec
            FROM (
                SELECT
                    f.run_batch                                    AS run_batch,
                    n.node_run_id                                  AS node_run_id,
                    n.node_id                                      AS task_id,
                    NVL(n.node_name, c.node_name)                  AS task_name,
                    NVL(c.project_id, f.project_id)                AS project_id,
                    p.project_name                                 AS project_name,
                    n.run_state                                    AS run_state,
                    NVL(n.start_time, n.creation_date)             AS start_time,
                    NVL(n.duration_sec, 0)                         AS duration_sec
                FROM bdst_dev_node_run n
                INNER JOIN bdst_dev_flow_run f ON f.run_id = n.run_id
                LEFT JOIN bdst_dev_catalog  c ON c.catalog_id = n.node_id
                LEFT JOIN bdst_dev_project  p ON p.project_id = NVL(c.project_id, f.project_id)
                WHERE n.run_state IN ('success', 'failed')
            #if ($P.project_id && $P.project_id != '')
                  AND NVL(c.project_id, f.project_id) = :project_id
            #end
            #if ($P.task_id && $P.task_id != '')
                  AND n.node_id = :task_id
            #end
            #if ($P.run_state && $P.run_state != '')
                  AND n.run_state = :run_state
            #end
            #if ($P.begin_time && $P.begin_time != '')
                  AND NVL(n.start_time, n.creation_date) >= TO_DATE(:begin_time, 'YYYY-MM-DD')
            #end
            #if ($P.end_time && $P.end_time != '')
                  AND NVL(n.start_time, n.creation_date) < TO_DATE(:end_time, 'YYYY-MM-DD') + 1
            #end
                ORDER BY NVL(n.start_time, n.creation_date) DESC, n.node_run_id DESC
                LIMIT 30
            ) t
            ORDER BY t.start_time ASC
            
        ]]>
    </database>
</sqlMap>