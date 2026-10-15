<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DevStat">
    <database id="selectTaskRunExport" description="" >
        <![CDATA[
            ## 数据映射文件(database)：任务执行统计 - 导出明细（与 selectTaskRunDetailList 同口径，不落分页）
            ## 单次最多导出 5000 条，避免筛选条件过宽时把整表拉进前端；页面对达到上限的情况给出提示
            SELECT
                t.run_batch,
                t.project_name,
                t.task_name,
                t.run_state,
                t.start_time,
                t.end_time,
                t.duration_sec,
                t.read_rows,
                t.write_rows,
                t.fail_rows,
                t.error_msg
            FROM (
                SELECT
                    f.run_batch                                    AS run_batch,
                    p.project_name                                 AS project_name,
                    NVL(n.node_name, c.node_name)                  AS task_name,
                    n.run_state                                    AS run_state,
                    NVL(n.start_time, n.creation_date)             AS start_time,
                    n.end_time                                     AS end_time,
                    NVL(n.duration_sec, 0)                         AS duration_sec,
                    NVL(n.read_rows, 0)                            AS read_rows,
                    NVL(n.write_rows, 0)                           AS write_rows,
                    NVL(n.fail_rows, 0)                            AS fail_rows,
                    n.error_msg                                    AS error_msg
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
            #if ($P.run_batch && $P.run_batch != '')
                  AND f.run_batch = :run_batch
            #end
            #if ($P.run_state && $P.run_state != '')
                  AND n.run_state = :run_state
            #end
            #if ($P.keyword && $P.keyword != '')
                  AND (NVL(n.node_name, c.node_name) LIKE CONCAT('%', :keyword, '%') OR f.run_batch LIKE CONCAT('%', :keyword, '%'))
            #end
            #if ($P.begin_time && $P.begin_time != '')
                  AND NVL(n.start_time, n.creation_date) >= TO_DATE(:begin_time, 'YYYY-MM-DD')
            #end
            #if ($P.end_time && $P.end_time != '')
                  AND NVL(n.start_time, n.creation_date) < TO_DATE(:end_time, 'YYYY-MM-DD') + 1
            #end
                ORDER BY NVL(n.start_time, n.creation_date) DESC, n.node_run_id DESC
                LIMIT 5000
            ) t
            ORDER BY t.start_time DESC
            
        ]]>
    </database>
</sqlMap>