<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="selectRescatalogByLayer" description="" >
        <![CDATA[
            ## 数据映射文件(database)，按数据层(db_schema)查询可用资料集列表
            ## 供 /json/CleanTaskDataset.json 调用：入参 :db_schema，ods→hkbdst-ods，dw→hkbdst-dw
            ## 仅返回：已发布(rescatalog_state='20') + 已配置目标连接(target_connect_id非空) + 已建物理表(table_code非空)
            ## 这些资料集可直接作为清洗任务的源(ODS)/目标(DW)
            SELECT
              a.rescatalog_id,
              a.rescatalog_name,
              a.rescatalog_type,
              a.table_code,
              a.table_name,
              a.target_connect_id,
              c.database_type,
              c.db_schema
            FROM
              bdst_rescatalog a
              INNER JOIN db_config_connect c ON a.target_connect_id = c.connect_id
            WHERE
              c.db_schema = :db_schema
              AND a.rescatalog_state = '20'
              AND a.target_connect_id IS NOT NULL
              AND a.target_connect_id <> ''
              AND a.table_code IS NOT NULL
              AND a.table_code <> ''
            ORDER BY a.last_updated_date DESC
            
        ]]>
    </database>
</sqlMap>