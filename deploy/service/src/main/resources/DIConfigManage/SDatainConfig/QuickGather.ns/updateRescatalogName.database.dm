<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="QuickGather">
    <database id="updateRescatalogName" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 快速采集：同步资料集名称（任务改名时一并更新，物理表名 table_code 不变）
            UPDATE
              bdst_rescatalog
            SET
              rescatalog_name = :rescatalog_name,
              table_name = :rescatalog_name
            WHERE
              rescatalog_id = :rescatalog_id
            
        ]]>
    </database>
</sqlMap>