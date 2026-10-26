<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="updateTaskOutput" description="" >
        <![CDATA[
            ## 数据映射文件(database)：更新节点输出契约配置
            UPDATE bdst_dev_task
            SET
                output_mode          = #if ($P.output_mode && $P.output_mode != '') :output_mode #else 'auto' #end,
                output_provider      = #if ($P.output_provider && $P.output_provider != '') :output_provider #else 'engine' #end,
                output_statement     = #if ($P.output_statement) :output_statement #else 0 #end,
                output_table         = #if ($P.output_table && $P.output_table != '') :output_table #else NULL #end,
                output_empty_policy  = #if ($P.output_empty_policy && $P.output_empty_policy != '') :output_empty_policy #else 'empty' #end,
                output_schema        = #if ($P.output_schema && $P.output_schema != '') :output_schema #else NULL #end,
                last_updated_user_id = '$S.account',
                last_updated_date    = now()
            WHERE catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>