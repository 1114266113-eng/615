<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="selectRescatalogAndConfig" description="" >
        <![CDATA[
            
                SELECT DISTINCT
                    r.rescatalog_id,
                    r.comrescatalogrel,
                    r.db_connect_id,
                    r.data_class_url,
                    r.table_type,
                    r.rescatalog_code,
                    r.rescatalog_en,
                    r.rescatalog_name,
                    r.dep_id,
                    r.dep_name,
                    r.table_code,
                    r.table_name,
                    r.sharescope_id,
                    r.shareway_id,
                    r.rescatalog_type,
                    r.rescatalog_seq,
                    r.rescatalog_state,
                    r.version,
                    r.dep_number,
                    r.keywords,
                    r."CYCLE",
                    r.cycle_unit,
                    r.safe_level,
                    r.online_url,
                    r.service_info,
                    r.service_url,
                    r."LANGUAGE",
                    r.record_num,
                    r.save_type,
                    r.f_id,
                    r."comment",
                    r."apply",
                    r.page_views,
                    r.collects,
                    r.source_table_name,
                    r.memo,
                    r.created_user_id,
                    r.created_user_name,
                    r.creation_date,
                    r.last_updated_user_id,
                    r.last_updated_user_name,
                    r.last_updated_date,
                    r.last_updated_ip,
                    r.source_connect_id,
                    r.target_connect_id,          
                    dc.target_table_name,
                    mt.id,
                    CASE 
                        WHEN dc.rescatalog_id IS NOT NULL THEN '已配置'
                        ELSE '未配置'
                    END AS config_status
                FROM "bdst_rescatalog" r
                INNER JOIN "bdst_catalog_type_rel" t
                    ON r.rescatalog_id = t.rescatalog_id
                INNER JOIN "bdst_rescatalog_type" mt
                    ON t.rescatalog_type_id = mt.id
                LEFT JOIN "bdst_in_db_config" dc
                    ON r.rescatalog_id = dc.rescatalog_id
                WHERE t.rescatalog_type_id = :id
                ORDER BY r.creation_date DESC
            
        ]]>
    </database>
</sqlMap>