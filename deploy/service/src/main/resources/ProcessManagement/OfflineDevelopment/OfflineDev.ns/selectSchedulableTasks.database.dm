<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectSchedulableTasks" description="" >
        <![CDATA[
            ## 数据映射文件(database)：可调度节点（发布 + 配 cron），调度入口 = 节点 cron 触发所属流程
            ## 归属流程看 bdst_dev_catalog.flow_id（引用语义：节点可能挂在目录下、只被某条流程画布引用），
            ## 不能再看 parent_id——那样被引用的调度入口会被漏掉（流程永远不被定时触发）
            SELECT
                t.task_id,
                t.catalog_id,
                t.project_id,
                t.node_type,
                t.cycle,
                t.cron,
                t.release_state,
                c.node_name,
                c.flow_id
            FROM bdst_dev_task t
            INNER JOIN bdst_dev_catalog c ON c.catalog_id = t.catalog_id
            ## 归属流程必须是真正的作业流程：挂在目录/项目根下、没有被任何流程引用的节点定义不能当作调度入口
            INNER JOIN bdst_dev_catalog f ON f.catalog_id = c.flow_id
                 AND f.node_type = 'flow'
                 AND f.node_state = '10'
            WHERE t.release_state = '20'
              AND c.node_state = '10'
              AND c.pos_x IS NOT NULL
              AND t.cron IS NOT NULL
              AND t.cron <> ''
            ORDER BY t.task_id ASC
            
        ]]>
    </database>
</sqlMap>