<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="selectRescataLogNew" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/10 16:10:22
            SELECT
              rescatalog_id,
              comrescatalogrel,
              db_connect_id,
              data_class_url,
              table_type,
              rescatalog_code,
              rescatalog_en,
              rescatalog_name,
              dep_id,
              dep_name,
              table_code,
              table_name,
              sharescope_id,
              shareway_id,
              rescatalog_type,
              rescatalog_seq,
              rescatalog_state,
              version,
              datasource_type,
              dep_number,
              keywords,
              CYCLE,
              cycle_unit,
              safe_level,
              online_url,
              service_info,
              service_url,
              LANGUAGE,
              record_num,
              save_type,
              f_id,
              "comment",
              apply,
              page_views,
              collects,
              source_table_name,
              memo,
              created_user_id,
              created_user_name,
              creation_date,
              last_updated_user_id,
              last_updated_user_name,
              last_updated_date,
              last_updated_ip,
              source_connect_id,
              target_connect_id
            FROM
              bdst_rescatalog
            
              where 1=1
               #if ($P.rescatalog_id && $P.rescatalog_id != '')
                AND rescatalog_id = :rescatalog_id
              #end
        ]]>
    </database>
</sqlMap>