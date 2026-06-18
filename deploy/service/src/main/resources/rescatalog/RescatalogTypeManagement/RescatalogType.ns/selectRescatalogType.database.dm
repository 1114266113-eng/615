<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogType">
    <database id="selectRescatalogType" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/28 13:39:56
            SELECT
              id,
              code,
              text,
              belongto,
              grade,
              sequence,
              pic1,
              pic2,
              pic1name,
              pic2name,
              memo,
              created_user_id,
              created_user_name,
              created_time,
              last_updated_user_id,
              last_updated_user_name,
              last_updated_date,
              last_updated_ip,
              root_id
            FROM
              bdst_rescatalog_type
            WHERE
              1=1
            #if ($P.text && $P.text != '')
                AND text LIKE CONCAT('%', :text, '%')
            #end
            #if ($P.belongto && $P.belongto != '')
                AND root_id in (:belongto)
            #end 
            ORDER BY grade, sequence
            
        ]]>
    </database>
</sqlMap>