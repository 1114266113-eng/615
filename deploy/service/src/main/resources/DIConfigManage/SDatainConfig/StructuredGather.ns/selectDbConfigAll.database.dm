<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="StructuredGather">
    <database id="selectDbConfigAll" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/11 11:55:17
            SELECT 
                c.*,
                r.rescatalog_name,
                r.table_name
            FROM bdst_in_db_config c
            LEFT JOIN bdst_rescatalog r ON c.rescatalog_id = r.rescatalog_id
            WHERE 1=1
                AND (c.gather_type = '0' OR c.gather_type IS NULL)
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
                #if ($P.created_user_name && $P.created_user_name != '')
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
            
                order by created_date desc
               
            
        ]]>
    </database>
</sqlMap>