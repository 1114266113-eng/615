<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInDbcon">
    <database id="updateFileCount" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/7/6 16:06:18
            update bdst_in_file_config
            set data_count = data_count + 1
            where in_file_config_id = :in_file_config_id
            
        ]]>
    </database>
</sqlMap>