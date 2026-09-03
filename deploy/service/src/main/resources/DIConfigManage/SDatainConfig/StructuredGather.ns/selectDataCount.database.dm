<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="StructuredGather">
    <database id="selectDataCount" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/8 13:45:12
            SELECT
             f.rescatalog_id,
              f.business_system_code,
              r.collection_time,
              f.created_user_name,
              r.data_count
            FROM
              bdst_in_db_config f
              INNER JOIN bdst_rescatalog r ON f.rescatalog_id = r.rescatalog_id;
        ]]>
    </database>
</sqlMap>