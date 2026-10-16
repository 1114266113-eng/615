<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectCatalogTree" description="" >
        <![CDATA[
            ## 数据映射文件(database)：离线开发目录树(#2)，根节点由项目行合成（kind=project）
            ## grade 为节点层级（平台树按 grade 排序），最深支持项目下 5 层，更深节点按 5 层兜底
            ##
            ## 目录树与作业流程图是同一份数据（bdst_dev_catalog）：已放置到画布的节点同样出现在这里，
            ## 位置就是它在树上的真实位置（挂在流程目录下的显示在流程下，被流程引用的仍在原来的目录下），
            ## 所以「画布新增 / 改名 / 改脚本 / 从画布移除」都会在树上看到。
            ## flow_count = 被几条作业流程引用，canvas_count = 已落位到几张流程画布上。
            SELECT
                tr.id,
                tr.belongto,
                tr.text,
                tr.sequence,
                tr.grade,
                tr.iconcls,
                tr.kind,
                tr.nodeType,
                tr.owner_id,
                tr.memo,
                tr.pos_x,
                tr.pos_y,
                tr.flow_id,
                tr.flow_count,
                tr.canvas_count,
                tr.release_state
            FROM (
                SELECT
                    p.project_id       AS id,
                    '0'                AS belongto,
                    p.project_name     AS text,
                    0                  AS sequence,
                    0                  AS grade,
                    'icon-project'     AS iconcls,
                    'project'          AS kind,
                    NULL               AS nodeType,
                    p.owner_id         AS owner_id,
                    p.memo             AS memo,
                    NULL               AS pos_x,
                    NULL               AS pos_y,
                    NULL               AS flow_id,
                    0                  AS flow_count,
                    0                  AS canvas_count,
                    NULL               AS release_state
                FROM bdst_dev_project p
                WHERE p.project_state = '10'
            #if ($P.project_id && $P.project_id != '')
                  AND p.project_id = :project_id
            #end
                UNION ALL
                SELECT
                    c.catalog_id,
                    c.parent_id,
                    c.node_name,
                    c.node_order,
                    CASE
                        WHEN r1.project_id IS NOT NULL THEN 1
                        WHEN r2.project_id IS NOT NULL THEN 2
                        WHEN r3.project_id IS NOT NULL THEN 3
                        WHEN r4.project_id IS NOT NULL THEN 4
                        ELSE 5
                    END,
                    CASE c.node_type
                        WHEN 'folder' THEN 'icon-folder'
                        WHEN 'flow'   THEN 'icon-flow'
                        ELSE 'icon-node'
                    END,
                    c.node_type,
                    t.node_type,
                    c.owner_id,
                    c.memo,
                    c.pos_x,
                    c.pos_y,
                    c.flow_id,
                    COALESCE(fn_stat.flow_count, 0)   AS flow_count,
                    COALESCE(fn_stat.canvas_count, 0) AS canvas_count,
                    t.release_state
                FROM bdst_dev_catalog c
                LEFT JOIN bdst_dev_catalog p1 ON p1.catalog_id = c.parent_id  AND p1.node_state = '10'
                LEFT JOIN bdst_dev_project r1 ON r1.project_id = c.parent_id
                LEFT JOIN bdst_dev_catalog p2 ON p2.catalog_id = p1.parent_id AND p2.node_state = '10'
                LEFT JOIN bdst_dev_project r2 ON r2.project_id = p1.parent_id
                LEFT JOIN bdst_dev_catalog p3 ON p3.catalog_id = p2.parent_id AND p3.node_state = '10'
                LEFT JOIN bdst_dev_project r3 ON r3.project_id = p2.parent_id
                LEFT JOIN bdst_dev_project r4 ON r4.project_id = p3.parent_id
                LEFT JOIN bdst_dev_task t ON t.catalog_id = c.catalog_id
                LEFT JOIN (
                    SELECT
                        catalog_id,
                        COUNT(flow_id) AS flow_count,
                        COUNT(CASE WHEN pos_x IS NOT NULL THEN 1 END) AS canvas_count
                    FROM bdst_dev_flow_node
                    GROUP BY catalog_id
                ) fn_stat ON fn_stat.catalog_id = c.catalog_id
                WHERE c.node_state = '10'
            #if ($P.project_id && $P.project_id != '')
                  AND c.project_id = :project_id
            #end
            #if ($P.node_name && $P.node_name != '')
                  AND c.node_name LIKE CONCAT('%', :node_name, '%')
            #end
            ) tr
            ORDER BY tr.grade ASC, tr.sequence ASC, tr.text ASC
            
        ]]>
    </database>
</sqlMap>
