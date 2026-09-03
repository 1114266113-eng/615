<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInGather">
    <database id="selectAll" description="" >
        <![CDATA[
            SELECT 
                f.business_system_code,
                f.rescatalog_id,
                DATE_FORMAT(r.collection_time, '%Y-%m-%d %H:%i:%s') as collection_time,
            r.data_count as data_count   -- 或者只选需要的字段
            FROM bdst_in_file_config f
            INNER JOIN bdst_rescatalog r ON f.rescatalog_id = r.rescatalog_id;
        ]]>
    </database>
</sqlMap>