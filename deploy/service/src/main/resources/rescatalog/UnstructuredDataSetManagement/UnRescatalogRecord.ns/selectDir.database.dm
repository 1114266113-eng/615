<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="UnRescatalogRecord">
    <database id="selectDir" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/16 09:30:36
            SELECT
                t.*
            FROM (
                SELECT
                    @pid AS _pid,
                    (SELECT belongto FROM bdst_rescatalog_type WHERE id = @pid) AS _belongto,
                    @pid := (SELECT belongto FROM bdst_rescatalog_type WHERE id = @pid)
                FROM
                    bdst_rescatalog_type,
                    (SELECT @pid := :bdst_rescatalog_type_id) init
                WHERE @pid IS NOT NULL
            ) tmp
            JOIN bdst_rescatalog_type t ON tmp._pid = t.id
            ORDER BY grade
        ]]>
    </database>
</sqlMap>