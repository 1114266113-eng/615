<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="updateTaskTargetConnect" description="" >
        <![CDATA[
            ## 数据映射文件(database)：保存节点执行库（SQL 节点在脚本编辑器里选库后随脚本落库）
            UPDATE bdst_dev_task
            SET
                target_connect_id    = :target_connect_id,
                last_updated_user_id = '$S.account',
                last_updated_date    = now()
            WHERE catalog_id = :catalog_id
            
        ]]>
    </database>
</sqlMap>