<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectProject" description="" >
        <![CDATA[
            ## 数据映射文件(database)：离线开发项目列表(#1)
            SELECT
                p.project_id,
                p.project_code,
                p.project_name,
                p.owner_id,
                p.memo,
                p.project_state,
                p.creation_date
            FROM bdst_dev_project p
            WHERE p.project_state = '10'
            #if ($P.project_id && $P.project_id != '')
                AND p.project_id = :project_id
            #end
            #if ($P.project_code && $P.project_code != '')
                AND p.project_code = :project_code
            #end
            #if ($P.project_name && $P.project_name != '')
                AND p.project_name LIKE CONCAT('%', :project_name, '%')
            #end
            ORDER BY p.creation_date DESC
            
        ]]>
    </database>
</sqlMap>