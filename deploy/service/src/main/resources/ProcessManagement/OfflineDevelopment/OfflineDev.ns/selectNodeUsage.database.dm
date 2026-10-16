<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectNodeUsage" description="" >
        <![CDATA[
            ## 数据映射文件(database)：某个离线开发节点被哪些作业流程引用（删除前的提示用）
            ## 引用口径：bdst_dev_flow_node（一个节点可以同时归属于多个流程画布，返回多行）
            SELECT
                n.catalog_id   AS node_id,
                n.node_name    AS node_name,
                n.project_id   AS project_id,
                fn.pos_x       AS pos_x,
                f.catalog_id   AS flow_id,
                f.node_name    AS flow_name
            FROM bdst_dev_flow_node fn
            INNER JOIN bdst_dev_catalog n ON n.catalog_id = fn.catalog_id
            INNER JOIN bdst_dev_catalog f ON f.catalog_id = fn.flow_id
                                         AND f.node_type = 'flow'
                                         AND f.node_state = '10'
            WHERE n.catalog_id = :catalog_id
            #if ($P.project_id && $P.project_id != '')
              AND n.project_id = :project_id
            #end
            ORDER BY f.node_name ASC
            
        ]]>
    </database>
</sqlMap>