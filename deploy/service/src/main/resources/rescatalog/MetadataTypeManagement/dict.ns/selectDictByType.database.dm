<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="dict">
    <database id="selectDictByType" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/28 09:20:39
            SELECT
              id,
              type,
              type_name,
              code,
              text,
              memo,
              seq,
              is_del,
              belongto,
              path,
              grade
            FROM
              ts_dict
            WHERE
              type = :type 
        ]]>
    </database>
</sqlMap>