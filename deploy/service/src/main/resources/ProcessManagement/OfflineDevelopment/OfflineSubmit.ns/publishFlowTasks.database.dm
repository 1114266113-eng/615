<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineSubmit">
    <database id="publishFlowTasks" description="" >
        <![CDATA[
            ## 数据映射文件(database)：审核通过后发布（该流程下所有节点置为已发布，进入调度范围）
            UPDATE bdst_dev_task
            SET
                release_state        = '20',
                last_updated_user_id = '$S.account',
                last_updated_date    = now()
            WHERE catalog_id IN (
                SELECT c.catalog_id
                FROM bdst_dev_catalog c
                WHERE c.parent_id = :flow_id
                  AND c.node_state = '10'
            )
            
        ]]>
    </database>
</sqlMap>