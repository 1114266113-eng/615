<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="StructuredGather">
    <database id="selectLatestRecordSuccess" description="" >
        <![CDATA[
            ## 数据映射文件(database)，按资料集ID查询最近一次采集记录的采集成功条数
            ## 关联链路：bdst_in_db_config（采集任务） IN_DB_CONFIG_ID → bdst_in_config_record（采集记录） BDST_IN_CONFIG_ID
            SELECT
                r.SUCCESS_DATA_COUNT AS success_data_count
            FROM bdst_in_config_record r
            INNER JOIN bdst_in_db_config c ON r.BDST_IN_CONFIG_ID = c.in_db_config_id
            WHERE c.RESCATALOG_ID = :rescatalog_id
            ORDER BY r.DATE_TIME DESC
            LIMIT 1
            
        ]]>
    </database>
</sqlMap>