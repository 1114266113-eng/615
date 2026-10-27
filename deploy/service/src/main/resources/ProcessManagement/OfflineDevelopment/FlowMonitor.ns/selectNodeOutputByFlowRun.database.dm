<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FlowMonitor">
    <database id="selectNodeOutputByFlowRun" description="" >
        <![CDATA[
            ## 数据映射文件(database)：查询流程实例下的全部节点输出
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
                source_sql,
                error_msg,
                creation_date,
                expire_date
            FROM bdst_dev_node_output
            WHERE run_id = :run_id
            ORDER BY creation_date ASC
            
        ]]>
    </database>
</sqlMap>