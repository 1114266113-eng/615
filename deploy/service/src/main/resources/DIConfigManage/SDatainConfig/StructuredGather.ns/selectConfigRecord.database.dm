<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="StructuredGather">
    <database id="selectConfigRecord" description="" >
        <![CDATA[
            ## 数据映射文件(database)，采集记录查询
            ## 关联链路：目录树分类 → bdst_catalog_type_rel → bdst_rescatalog → bdst_in_db_config → bdst_in_config_record
            SELECT
                r.BDST_IN_CONFIG_RECORD_ID AS bd_in_config_record_id,
                r.BDST_IN_CONFIG_ID          AS in_db_config_id,
                c.in_db_config_name,
                rr.rescatalog_name           AS rescatalog_name,
                c.source_table_name          AS source_table_name,
                c.target_table_name          AS target_table_name,
                sc.connect_name              AS source_connect_name,
                tc.connect_name              AS target_connect_name,
                r.DATA_COUNT                 AS data_count,
                r.SUCCESS_DATA_COUNT         AS success_data_count,
                r.DATE_TIME                  AS date_time,
                r.DURATION_TIME              AS duration_time,
                r.CREATED_USER_NAME          AS created_user_name,
                r.CREATED_USER_ID            AS created_user_id
            FROM bdst_in_config_record r
            INNER JOIN bdst_in_db_config c ON r.BDST_IN_CONFIG_ID = c.in_db_config_id
            LEFT JOIN bdst_rescatalog_record rr ON c.rescatalog_id = rr.rescatalog_record_id
            LEFT JOIN db_config_connect sc ON c.source_connect_id = sc.connect_id
            LEFT JOIN db_config_connect tc ON c.target_connect_id = tc.connect_id
            WHERE 1=1
                #if ($P.in_db_config_id && $P.in_db_config_id != '')
                    AND r.BDST_IN_CONFIG_ID = :in_db_config_id
                #end
                #if ($P.rescatalog_type_id && $P.rescatalog_type_id != '')
                    AND c.rescatalog_id IN (
                        SELECT rel.rescatalog_id
                        FROM bdst_catalog_type_rel rel
                        WHERE rel.rescatalog_type_id = :rescatalog_type_id
                    )
                #end
                #if ($P.in_db_config_name && $P.in_db_config_name != '')
                    AND c.in_db_config_name LIKE CONCAT('%', :in_db_config_name, '%')
                #end
                #if ($P.created_user_name && $P.created_user_name != '')
                    AND r.CREATED_USER_NAME LIKE CONCAT('%', :created_user_name, '%')
                #end
                #if ($P.date_time_start && $P.date_time_start != '')
                    AND r.DATE_TIME >= TO_DATE(:date_time_start, 'YYYY-MM-DD')
                #end
                #if ($P.date_time_end && $P.date_time_end != '')
                    AND r.DATE_TIME < TO_DATE(:date_time_end, 'YYYY-MM-DD') + 1
                #end
            ORDER BY r.DATE_TIME DESC
            
        ]]>
    </database>
</sqlMap>