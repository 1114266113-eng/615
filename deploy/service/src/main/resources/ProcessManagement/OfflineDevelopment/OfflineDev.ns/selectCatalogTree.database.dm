<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectCatalogTree" description="" >
        <![CDATA[
            ## 数据映射文件(database)：离线开发目录树(#2)，根节点由项目行合成（kind=project）
            ## grade 为节点层级（平台树按 grade 排序），最深支持项目下 5 层，更深节点按 5 层兜底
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