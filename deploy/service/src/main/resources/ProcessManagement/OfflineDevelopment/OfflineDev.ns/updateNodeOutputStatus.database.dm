<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="updateNodeOutputStatus" description="" >
        <![CDATA[
            ## 数据映射文件(database)：更新节点输出状态
            UPDATE bdst_dev_node_output
            SET
                status      = :status,
                row_count   = #if ($P.row_count) :row_count #else row_count #end,
                column_json = #if ($P.column_json && $P.column_json != '') :column_json #else column_json #end,
                inline_json = #if ($P.inline_json && $P.inline_json != '') :inline_json #else inline_json #end,
                source_sql  = #if ($P.source_sql && $P.source_sql != '') :source_sql #else source_sql #end,
                error_msg   = #if ($P.error_msg && $P.error_msg != '') :error_msg #else error_msg #end,
                expire_date = #if ($P.expire_date) :expire_date #else expire_date #end
            WHERE output_id = :output_id
            
        ]]>
    </database>
</sqlMap>