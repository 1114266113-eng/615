<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="fileConfig">
    <database id="selectAll" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/16 09:14:01
            select * from bdst_in_file_config
            where 1=1
            #if ($P.text && $P.text != '')
                AND r.text LIKE CONCAT('%', :text, '%')
            #end
            
        ]]>
    </database>
</sqlMap>