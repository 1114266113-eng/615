<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DevStat">
    <database id="selectProjectStat" description="" >
        <![CDATA[
            ## 数据映射文件(database)：任务执行统计 - 项目维度（按项目聚合节点执行）
            ## 口径：bdst_dev_node_run 一行 = 一次任务执行；只统计已结束的 success / failed
            ## 时间：执行时间取 NVL(start_time, creation_date)，重跑（只更新 start_time）也能落到新窗口
            SELECT
                p.project_id                                                              AS project_id,
                p.project_name                                                            AS project_name,
                COUNT(n.node_run_id)                                                      AS exec_count,
                SUM(CASE WHEN n.run_state = 'success' THEN 1 ELSE 0 END)                   AS success_count,
                SUM(CASE WHEN n.run_state = 'failed' THEN 1 ELSE 0 END)                    AS fail_count,
                COUNT(DISTINCT n.node_id)                                                  AS task_count,
                NVL(ROUND(AVG(n.duration_sec), 0), 0)                                      AS avg_duration_sec,
                NVL(SUM(n.write_rows), 0)                                                  AS write_rows,
                NVL(SUM(n.fail_rows), 0)                                                   AS fail_rows
            FROM bdst_dev_node_run n
            INNER JOIN bdst_dev_flow_run f ON f.run_id = n.run_id
            INNER JOIN bdst_dev_project  p ON p.project_id = f.project_id
            WHERE n.run_state IN ('success', 'failed')
            #if ($P.project_id && $P.project_id != '')
              AND p.project_id = :project_id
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
            GROUP BY p.project_id, p.project_name
            ORDER BY exec_count DESC
            
        ]]>
    </database>
</sqlMap>