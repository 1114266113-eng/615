<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogFile">
    <database id="selectList" description=""  beforeReturn="com.sunsheen.hearken.dev.service.utilcom.UpperToLowerCaseComponent">
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/18 14:28:28
            select *,CASE
            
            WHEN file_size >= 1073741824 THEN CONCAT(ROUND(file_size / 1073741824, 2), ' GB')
            
            WHEN file_size >= 1048576 THEN CONCAT(ROUND(file_size / 1048576, 2), ' MB')
            
            WHEN file_size >= 1024 THEN CONCAT(ROUND(file_size / 1024, 2), ' KB')
            
            ELSE CONCAT(file_size, ' B')
            
            END AS human_readable_size,
            FROM_UNIXTIME(file_modifyTime/1000, '%Y-%m-%d %H:%i:%s') AS file_modify_time
            from bdst_rescatalog_file where rescatalog_id = :rescatalog_id
            order by creation_date desc
        ]]>
    </database>
</sqlMap>