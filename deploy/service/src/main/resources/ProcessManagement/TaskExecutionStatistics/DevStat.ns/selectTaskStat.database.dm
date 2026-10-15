<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DevStat">
    <database id="selectTaskStat" description="" >
        <![CDATA[
            ## 数据映射文件(database)：任务执行统计 - 任务维度（按离线开发节点聚合）
            ## 节点名称优先取执行实例上的快照（node_name），节点被改名/删除时仍能统计到历史
            SELECT
                n.node_id                                                                  AS task_id,
                NVL(n.node_name, c.node_name)                                              AS task_name,
                NVL(c.project_id, f.project_id)                                            AS project_id,
                p.project_name                                                             AS project_name,
                COUNT(n.node_run_id)                                                       AS exec_count,
                SUM(CASE WHEN n.run_state = 'success' THEN 1 ELSE 0 END)                    AS success_count,
                SUM(CASE WHEN n.run_state = 'failed' THEN 1 ELSE 0 END)                     AS fail_count,
                NVL(ROUND(AVG(n.duration_sec), 0), 0)                                       AS avg_duration_sec,
                NVL(SUM(n.write_rows), 0)                                                   AS write_rows,
                NVL(SUM(n.fail_rows), 0)                                                    AS fail_rows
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
            GROUP BY n.node_id, n.node_name, c.node_name, c.project_id, f.project_id, p.project_name
            ORDER BY exec_count DESC, avg_duration_sec DESC
            
        ]]>
    </database>
</sqlMap>