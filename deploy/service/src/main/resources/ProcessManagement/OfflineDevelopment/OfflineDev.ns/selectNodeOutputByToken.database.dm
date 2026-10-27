<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectNodeOutputByToken" description="" >
        <![CDATA[
            ## 数据映射文件(database)：按Token查询节点输出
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
            WHERE run_id = :run_id
              AND node_id = :node_id
              AND output_name = :output_name
              AND execution_token = :execution_token
            
        ]]>
    </database>
</sqlMap>