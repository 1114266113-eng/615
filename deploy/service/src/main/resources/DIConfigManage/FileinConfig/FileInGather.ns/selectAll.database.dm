<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInGather">
    <database id="selectAll" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/8 14:03:38
            SELECT 
                f.*,
                rf.file_size
            FROM bdst_in_file_config f
            LEFT JOIN bdst_rescatalog_file rf ON f.rescatalog_id = rf.rescatalog_id
            
        ]]>
    </database>
</sqlMap>