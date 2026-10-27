<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectExpiredNodeOutput" description="" >
        <![CDATA[
            ## 数据映射文件(database)：清理任务查询过期或僵死的节点输出
            ## 只处理引擎代管（managed='10'）的记录：external 业务表永不清理
            ## 过期：expire_date 早于 :expired_before
            ## 僵死：status='creating' 且 creation_date 早于 :creating_before（进程崩在写表/发布中间）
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
            WHERE managed = '10'
              AND (
                    (expire_date IS NOT NULL AND expire_date < :expired_before)
                 OR (status = 'creating' AND creation_date < :creating_before)
              )
            ORDER BY creation_date ASC
            
        ]]>
    </database>
</sqlMap>