<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectSchedulableTasks" description="" >
        <![CDATA[
            ## 数据映射文件(database)：可调度入口（流程级 + 节点级），调度入口 = cron 触发所属流程
            ## 流程级：cron 落在流程自己的 bdst_dev_catalog 行（审核页「设置定时任务」写入）
            ## 节点级：cron 落在节点的 bdst_dev_task 行，且节点必须在画布上（pos_x 非空）才算调度入口
            ## 一个流程只允许一个入口，两种口径互斥（保存时已校验，这里再按 flow_id 归组兜底）
            SELECT
                tr.task_id,
                tr.catalog_id,
                tr.project_id,
                tr.node_type,
                tr.cycle,
                tr.cron,
                tr.release_state,
                tr.node_name,
                tr.flow_id
            FROM (
                ## 流程级调度：流程行 cron 非空即成为候选（目录表没有 release_state）；是否实际触发由调度器按审核门禁判定
                SELECT
                    CAST(NULL AS VARCHAR(64)) AS task_id,
                    c.catalog_id,
                    c.project_id,
                    c.node_type,
                    c.cycle,
                    c.cron,
                    CAST(NULL AS VARCHAR(8)) AS release_state,
                    c.node_name,
                    c.catalog_id AS flow_id
                FROM bdst_dev_catalog c
                WHERE c.node_type = 'flow'
                  AND c.node_state = '10'
                  AND c.cron IS NOT NULL
                  AND c.cron <> ''
                UNION ALL
                ## 节点级调度：已发布（release_state='20'）+ 在画布上 + cron 非空
                ## 归属流程看 bdst_dev_flow_node（支持一个节点属于多个流程画布，每个 (flow, node) 天然展开为一个调度入口）
                SELECT
                    t.task_id,
                    t.catalog_id,
                    t.project_id,
                    t.node_type,
                    t.cycle,
                    t.cron,
                    t.release_state,
                    c.node_name,
                    fn.flow_id
                FROM bdst_dev_task t
                INNER JOIN bdst_dev_catalog c ON c.catalog_id = t.catalog_id
                INNER JOIN bdst_dev_flow_node fn ON fn.catalog_id = c.catalog_id
                INNER JOIN bdst_dev_catalog f ON f.catalog_id = fn.flow_id
                     AND f.node_type = 'flow'
                     AND f.node_state = '10'
                WHERE t.release_state = '20'
                  AND c.node_state = '10'
                  AND fn.pos_x IS NOT NULL
                  AND t.cron IS NOT NULL
                  AND t.cron <> ''
            ) tr
            ORDER BY tr.flow_id ASC, tr.task_id ASC
            
        ]]>
    </database>
</sqlMap>