<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="StructuredGather">
    <database id="deleteDbConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/10 10:51:22
                    DELETE  c, f
                        FROM bdst_in_db_fieldmapping c
                        LEFT JOIN bdst_in_db_fieldmapping f ON c.in_db_config_id = f.in_db_config_id
                        WHERE c.in_db_config_id = :in_db_config_id;
        ]]>
    </database>
</sqlMap>