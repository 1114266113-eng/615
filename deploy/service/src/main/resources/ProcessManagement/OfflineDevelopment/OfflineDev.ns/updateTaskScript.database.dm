<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="updateTaskScript" description="" >
        <![CDATA[
            ## 数据映射文件(database)：保存节点脚本
            UPDATE bdst_dev_task
            SET
                code_content         = :code_content,
                last_updated_user_id = '$S.account',
                last_updated_date    = now()
            WHERE catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>