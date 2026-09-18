<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="QuickGather">
    <database id="selectTaskList" description="" >
        <![CDATA[
            ## 数据映射文件(database)，快速采集任务列表（供 /data/GridData.json 分页，仅查快速采集任务 gather_type=1）
            ## 注意：GridData 计数会把整条 SQL 包成派生表，派生表不允许重复列名；
            ## c.* 会带出 c.table_name 与 r.table_name 冲突，因此必须显式列名并对 r 侧重名列起别名
            SELECT
              c.in_db_config_id,
              c.rescatalog_id,
              c.in_db_config_name,
              c.source_connect_id,
              c.source_table_name,
              c.target_connect_id,
              c.target_table_name,
              c.table_code,
              c.incremental,
              c.incremental_type,
              c.incremental_field,
              c.incremental_value,
              c.incremental_time,
              c.business_system_code,
              c.gather_type,
              c.publish_state,
              c.cron_expr,
              c.memo,
              c.created_user_id,
              c.created_user_name,
              c.created_date,
              r.rescatalog_name,
              r.table_name AS rescatalog_table_name
            FROM bdst_in_db_config c
            LEFT JOIN bdst_rescatalog r ON c.rescatalog_id = r.rescatalog_id
            WHERE c.gather_type = '1'
                #if ($P.in_db_config_id && $P.in_db_config_id != '')
                    AND c.in_db_config_id = :in_db_config_id
                #end
                #if ($P.in_db_config_name && $P.in_db_config_name != '')
                    AND c.in_db_config_name LIKE CONCAT('%', :in_db_config_name, '%')
                #end
                #if ($P.source_table_name && $P.source_table_name != '')
                    AND c.source_table_name LIKE CONCAT('%', :source_table_name, '%')
                #end
                #if ($P.business_system_code && $P.business_system_code != '')
                    AND c.business_system_code = :business_system_code
                #end
                #if ($P.created_date_start && $P.created_date_start != '')
                    AND DATE(c.created_date) >= :created_date_start
                #end
                #if ($P.created_date_end && $P.created_date_end != '')
                    AND DATE(c.created_date) <= :created_date_end
                #end
            ORDER BY c.created_date DESC
            
        ]]>
    </database>
</sqlMap>