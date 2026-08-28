<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OnDemandSql">
    <database id="insert" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/8/28
            ## 插入一条资料集按需获取语句
            INSERT INTO bdst_rescatalog_query
              (rescatalog_id, query_content, db_type, created_user_id, creation_date, last_updated_date)
            VALUES
              (:rescatalog_id, :query_content, :db_type, :created_user_id, NOW(), NOW())
            
        ]]>
    </database>
</sqlMap>