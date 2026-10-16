<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineSubmit">
    <database id="selectReviewTree" description="" >
        <![CDATA[
            ## 数据映射文件(database)：审核页左侧树（项目 → 流程 → 节点，只挂有提交记录的层级，带审核态）
            ## 每个流程/节点取「最近一次提交」（submit_date 最大），避免历史提交在树上重复出现
            SELECT
                tr.id,
                tr.belongto,
                tr.text,
                tr.sequence,
                tr.grade,
                tr.iconcls,
                tr.kind,
                tr.project_id,
                tr.submit_id,
                tr.biz_type,
                tr.biz_id,
                tr.biz_name,
                tr.audit_state,
                tr.submit_user_id,
                tr.submit_user_name,
                tr.submit_date,
                tr.node_type,
                tr.cycle,
                tr.cron,
                tr.flow_id
            FROM (
                SELECT
                    p.project_id   AS id,
                    '0'            AS belongto,
                    p.project_name AS text,
                    0              AS sequence,
                    0              AS grade,
                    'icon-project' AS iconcls,
                    'project'      AS kind,
                    p.project_id   AS project_id,
                    NULL           AS submit_id,
                    NULL           AS biz_type,
                    NULL           AS biz_id,
                    NULL           AS biz_name,
                    NULL           AS audit_state,
                    NULL           AS submit_user_id,
                    NULL           AS submit_user_name,
                    NULL           AS submit_date,
                    NULL           AS node_type,
                    NULL           AS cycle,
                    NULL           AS cron,
                    NULL           AS flow_id
                FROM bdst_dev_project p
                WHERE p.project_state = '10'
                #if ($P.project_id && $P.project_id != '')
                  AND p.project_id = :project_id
                #end
                  AND EXISTS (
                      SELECT 1 FROM bdst_dev_submit s
                      WHERE s.project_id = p.project_id
                #if ($P.audit_state && $P.audit_state != '')
                        AND s.audit_state = :audit_state
                #end
                #if ($P.biz_type && $P.biz_type != '')
                        AND s.biz_type = :biz_type
                #end
                  )
                UNION ALL
                SELECT
                    c.catalog_id,
                    c.project_id,
                    c.node_name,
                    c.node_order,
                    1,
                    'icon-flow',
                    'flow',
                    c.project_id,
                    s.submit_id,
                    s.biz_type,
                    s.biz_id,
                    s.biz_name,
                    s.audit_state,
                    s.submit_user_id,
                    u.user_name,
                    s.submit_date,
                    'flow',
                    ## 流程级调度：cron / cycle 落在流程自己的 bdst_dev_catalog 行（审核页「设置定时任务」写入），
                    ## 不是节点任务行（流程没有 bdst_dev_task 行），所以这里取 c.cycle / c.cron
                    c.cycle,
                    c.cron,
                    c.catalog_id
                FROM bdst_dev_catalog c
                LEFT JOIN bdst_dev_submit s ON s.biz_id = c.catalog_id
                                          AND s.biz_type = 'flow'
                                          AND s.submit_date = (
                                              SELECT MAX(s2.submit_date) FROM bdst_dev_submit s2
                                              WHERE s2.biz_id = c.catalog_id AND s2.biz_type = 'flow'
                                          )
                #if ($P.audit_state && $P.audit_state != '')
                                          AND s.audit_state = :audit_state
                #end
                #if ($P.biz_type && $P.biz_type != '')
                                          AND s.biz_type = :biz_type
                #end
                LEFT JOIN ts_user u ON u.account = s.submit_user_id
                WHERE c.node_type = 'flow'
                  AND c.node_state = '10'
                ## 只返回「有提交记录」的流程：流程级提交命中上面的 LEFT JOIN 即有值（audit_state 过滤也在那个 JOIN 里）。
                ## 不能用「子节点有 node 提交」来判流程行——流程刚提交、节点还没单独提交时会被整行过滤掉，
                ## 审核页就看不到这条待审流程（只提交了节点的流程，其节点行在下面单独返回，前端挂到项目下）。
                  AND s.submit_id IS NOT NULL
                #if ($P.project_id && $P.project_id != '')
                  AND c.project_id = :project_id
                #end
                UNION ALL
                SELECT
                    n.catalog_id,
                    ## 节点挂在「归属流程」下：节点可能被流程引用、家在别的目录（parent_id 不是流程），
                    ## 所以优先取 flow_id，历史数据（flow_id 为空）退回 parent_id，保证审核树层级不乱
                    COALESCE(n.flow_id, n.parent_id),
                    n.node_name,
                    n.node_order,
                    2,
                    'icon-node',
                    'node',
                    n.project_id,
                    s.submit_id,
                    s.biz_type,
                    s.biz_id,
                    s.biz_name,
                    s.audit_state,
                    s.submit_user_id,
                    u.user_name,
                    s.submit_date,
                    t.node_type,
                    t.cycle,
                    t.cron,
                    COALESCE(n.flow_id, n.parent_id)
                FROM bdst_dev_catalog n
                INNER JOIN bdst_dev_submit s ON s.biz_id = n.catalog_id
                                            AND s.biz_type = 'node'
                                            AND s.submit_date = (
                                                SELECT MAX(s2.submit_date) FROM bdst_dev_submit s2
                                                WHERE s2.biz_id = n.catalog_id AND s2.biz_type = 'node'
                                            )
                LEFT JOIN bdst_dev_task t ON t.catalog_id = n.catalog_id
                LEFT JOIN ts_user u ON u.account = s.submit_user_id
                WHERE n.node_state = '10'
                #if ($P.project_id && $P.project_id != '')
                  AND n.project_id = :project_id
                #end
                #if ($P.audit_state && $P.audit_state != '')
                  AND s.audit_state = :audit_state
                #end
                #if ($P.biz_type && $P.biz_type != '')
                  AND s.biz_type = :biz_type
                #end
            ) tr
            ORDER BY tr.grade ASC, tr.sequence ASC, tr.text ASC
            
        ]]>
    </database>
</sqlMap>
