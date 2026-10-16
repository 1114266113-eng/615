<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineSubmit">
    <database id="publishFlowTasks" description="" >
        <![CDATA[
            ## 数据映射文件(database)：审核通过后发布（本流程画布上的节点置为已发布，进入调度范围）
            ## 口径同画布：本流程画布上的节点（pos_x 非空）；已从画布移除的节点不随流程发布
            UPDATE bdst_dev_task
            SET
                release_state        = '20',
                last_updated_user_id = '$S.account',
                last_updated_date    = now()
            WHERE catalog_id IN (
                SELECT fn.catalog_id
                FROM bdst_dev_flow_node fn
                INNER JOIN bdst_dev_catalog c ON c.catalog_id = fn.catalog_id
                WHERE fn.flow_id = :flow_id
                  AND fn.pos_x IS NOT NULL
                  AND c.node_state = '10'
            )
            
        ]]>
    </database>
</sqlMap>