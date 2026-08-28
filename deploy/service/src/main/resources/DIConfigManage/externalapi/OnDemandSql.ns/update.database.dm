<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OnDemandSql">
    <database id="update" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/8/28
            ## 按资料集ID更新已保存的按需获取语句
            UPDATE bdst_rescatalog_query
            SET
              query_content = :query_content,
              db_type = :db_type,
              last_updated_user_id = :last_updated_user_id,
              last_updated_date = NOW()
            WHERE
              rescatalog_id = :rescatalog_id
            
        ]]>
    </database>
</sqlMap>