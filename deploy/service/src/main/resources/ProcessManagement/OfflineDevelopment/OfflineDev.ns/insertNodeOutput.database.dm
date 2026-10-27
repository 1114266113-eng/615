<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="insertNodeOutput" description="" >
        <![CDATA[
            ## 数据映射文件(database)：登记节点输出
            INSERT INTO bdst_dev_node_output (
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
            ) VALUES (
                :output_id,
                :run_id,
                :flow_id,
                :node_id,
                #if ($P.node_alias && $P.node_alias != '') :node_alias #else NULL #end,
                :output_name,
                :output_kind,
                :provider,
                #if ($P.managed && $P.managed != '') :managed #else '10' #end,
                :status,
                :execution_token,
                #if ($P.attempt_no) :attempt_no #else 0 #end,
                #if ($P.connect_id && $P.connect_id != '') :connect_id #else NULL #end,
                #if ($P.table_name && $P.table_name != '') :table_name #else NULL #end,
                #if ($P.row_count) :row_count #else 0 #end,
                #if ($P.column_json && $P.column_json != '') :column_json #else NULL #end,
                #if ($P.inline_json && $P.inline_json != '') :inline_json #else NULL #end,
                #if ($P.source_sql && $P.source_sql != '') :source_sql #else NULL #end,
                #if ($P.error_msg && $P.error_msg != '') :error_msg #else NULL #end,
                now(),
                #if ($P.expire_date) :expire_date #else NULL #end
            )
            
        ]]>
    </database>
</sqlMap>