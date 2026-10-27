<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectLatestNodeOutput" description="" >
        <![CDATA[
            ## 数据映射文件(database)：查询节点最近一次成功输出
            SELECT
                output_id,
                run_id,
                flow_id,
                node_id,
                node_alias,
                output_name,
                output_kind,
                provider,
                managed,
                status,
                execution_token,
                attempt_no,
                connect_id,
                table_name,
                row_count,
                column_json,
                inline_json,
                source_sql,
                error_msg,
                creation_date,
                expire_date
            FROM bdst_dev_node_output
            WHERE (
              #if ($P.node_id && $P.node_id != '')
                node_id = :node_id
              #elseif ($P.catalog_id && $P.catalog_id != '')
                node_id = :catalog_id
              #else
                1 = 0
              #end
            )
              AND output_name = :output_name
              AND status = 'active'
            ORDER BY creation_date DESC
            
        ]]>
    </database>
</sqlMap>