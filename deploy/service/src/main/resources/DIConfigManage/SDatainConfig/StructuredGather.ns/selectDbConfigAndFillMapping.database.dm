<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="StructuredGather">
    <database id="selectDbConfigAndFillMapping" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/10 10:29:52
            SELECT 
                -- 配置主表信息
                c.in_db_config_id,
                c.rescatalog_id,
                c.in_db_config_name,
                c.target_connect_id,
                c.target_table_name,
                c.table_code,
                c.table_name,
                c.source_connect_id,
                c.source_table_name,
                c.incremental,
                c.incremental_type,
                c.incremental_field,
                c.incremental_value,
                c.incremental_time,
                c.created_user_id,
                c.created_user_name,
                c.created_date,
                c.last_updated_date,
                c.memo,
                -- 字段映射信息
                f.in_config_fieldmapping_id,
                f.source_field,
                f.target_field,
                f.source_field_name,
                f.target_field_name,
                f.source_field_type,
                f.target_field_type
            FROM bdst_in_db_config c
            LEFT JOIN bdst_in_db_fieldmapping f 
                ON c.in_db_config_id = f.in_db_config_id
            WHERE 1=1
                #if ($P.in_db_config_id && $P.in_db_config_id != '')
                    AND c.in_db_config_id = :in_db_config_id
                #end
                   #if ($P.rescatalog_id && $P.rescatalog_id != '')
                    AND c.rescatalog_id = :rescatalog_id
                #end
                #if ($P.rescatalog_name && $P.rescatalog_name != '')
                    AND r.rescatalog_name LIKE CONCAT('%', :rescatalog_name, '%')
                #end
                #if ($P.in_db_config_name && $P.in_db_config_name != '')
                    AND c.in_db_config_name LIKE CONCAT('%', :in_db_config_name, '%')
                #end
                     #if($P.created_user_name && $P.created_user_name != '')
              AND c.created_user_name LIKE CONCAT('%', :created_user_name, '%')
                 #end
                #if ($P.created_date_start && $P.created_date_start != '')
                    AND DATE(c.created_date) >= :created_date_start
                #end
                #if ($P.created_date_end && $P.created_date_end != '')
                    AND DATE(c.created_date) <= :created_date_end
                #end
                 #if ($P.incremental && $P.incremental != '')
                    AND c.incremental = :incremental
                #end
            ORDER BY c.created_date DESC
        ]]>
    </database>
</sqlMap>