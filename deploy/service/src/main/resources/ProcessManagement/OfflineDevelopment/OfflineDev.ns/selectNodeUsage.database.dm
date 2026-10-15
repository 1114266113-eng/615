<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectNodeUsage" description="" >
        <![CDATA[
            ## 数据映射文件(database)：某个离线开发节点被哪个作业流程引用（删除前的提示用）
            ## 引用口径：bdst_dev_catalog.flow_id = 归属流程（一个节点同时只归属一个流程画布）；
            ## 结果 0 行表示该节点没有上任何流程画布（普通目录下的独立节点定义）。
            ## 节点在树上的位置由 parent_id 决定，可能仍挂在原目录下——「被引用」不等于「家在流程目录下」
            SELECT
                n.catalog_id   AS node_id,
                n.node_name    AS node_name,
                n.project_id   AS project_id,
                n.pos_x        AS pos_x,
                f.catalog_id   AS flow_id,
                f.node_name    AS flow_name
            FROM bdst_dev_catalog n
            INNER JOIN bdst_dev_catalog f ON f.catalog_id = n.flow_id
                                         AND f.node_type = 'flow'
                                         AND f.node_state = '10'
            WHERE n.catalog_id = :catalog_id
            #if ($P.project_id && $P.project_id != '')
              AND n.project_id = :project_id
            #end
            
        ]]>
    </database>
</sqlMap>