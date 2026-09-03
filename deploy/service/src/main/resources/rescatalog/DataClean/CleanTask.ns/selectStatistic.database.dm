<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="selectStatistic" description="" >
        <![CDATA[
            ## 数据映射文件(database)，清洗任务三分类统计（含今日维度）
            ##
            ## 一次查询同时返回：
            ##   全量（可按 start_date / end_date 过滤区间）：success_count / exception_count / total_count
            ##   今日（固定，不受区间参数影响）：today_success_count / today_exception_count / today_total_count
            ##   正在执行：running_count（瞬时状态，不受时间维度影响）
            ##
            ## 分类口径与 selectInstanceList 严格一致，两处需同步修改。
            ## 僵尸实例（status IN ('0','1') 但心跳超 5 分钟）计入 exception、不计入 running。
            SELECT
              SUM(
                CASE
                  WHEN i.status IN ('0', '1')
                   AND COALESCE(i.heartbeat_time, i.creation_date) >= DATE_SUB(NOW(), INTERVAL 5 MINUTE)
                  THEN 1 ELSE 0
                END
              ) AS running_count,
              SUM(CASE WHEN i.status = '2' THEN 1 ELSE 0 END) AS success_count,
              SUM(
                CASE
                  WHEN i.status IN ('3', '4') THEN 1
                  WHEN i.status IN ('0', '1')
                   AND COALESCE(i.heartbeat_time, i.creation_date) < DATE_SUB(NOW(), INTERVAL 5 MINUTE)
                  THEN 1
                  ELSE 0
                END
              ) AS exception_count,
              COUNT(*) AS total_count,
              SUM(
                CASE
                  WHEN i.status = '2' AND DATE(i.creation_date) = CURDATE()
                  THEN 1 ELSE 0
                END
              ) AS today_success_count,
              SUM(
                CASE
                  WHEN (
                        i.status IN ('3', '4')
                        OR (
                             i.status IN ('0', '1')
                             AND COALESCE(i.heartbeat_time, i.creation_date) < DATE_SUB(NOW(), INTERVAL 5 MINUTE)
                           )
                      )
                   AND DATE(i.creation_date) = CURDATE()
                  THEN 1 ELSE 0
                END
              ) AS today_exception_count,
              SUM(CASE WHEN DATE(i.creation_date) = CURDATE() THEN 1 ELSE 0 END) AS today_total_count
            FROM
              bdst_clean_task_instance i
            WHERE
              1 = 1
              #if ($P.start_date && $P.start_date != '')
              AND DATE(i.creation_date) >= :start_date
              #end
              #if ($P.end_date && $P.end_date != '')
              AND DATE(i.creation_date) <= :end_date
              #end
        ]]>
    </database>
</sqlMap>