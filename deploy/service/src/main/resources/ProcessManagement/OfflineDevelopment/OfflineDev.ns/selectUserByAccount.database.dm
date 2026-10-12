<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectUserByAccount" description="" >
        <![CDATA[
            ## 数据映射文件(database)：按 account 校验责任人（Q9：只存 account）
            SELECT
                u.user_id,
                u.account,
                u.user_name,
                u.user_status
            FROM ts_user u
            WHERE u.account = :account
              AND u.is_deleted = 0
              AND u.user_status = 1
            
        ]]>
    </database>
</sqlMap>