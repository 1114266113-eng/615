<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineSubmit">
    <database id="publishNodeTask" description="" >
        <![CDATA[
            ## 数据映射文件(database)：单节点提交审核通过后的发布
            UPDATE bdst_dev_task
            SET
                release_state        = '20',
                last_updated_user_id = '$S.account',
                last_updated_date    = now()
            WHERE catalog_id = :biz_id
            
        ]]>
    </database>
</sqlMap>