<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OnDemandSql">
    <database id="selectByRescatalog" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/8/28
            ## 按资料集ID查询已保存的按需获取语句
            SELECT
              q.rescatalog_id,
              q.query_content,
              q.db_type,
              q.creation_date,
              q.last_updated_date
            FROM
              bdst_rescatalog_query q
            WHERE
              q.rescatalog_id = :rescatalog_id
            
        ]]>
    </database>
</sqlMap>