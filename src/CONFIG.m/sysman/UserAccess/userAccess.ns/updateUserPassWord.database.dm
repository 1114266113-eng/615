<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="userAccess">
    <database id="updateUserPassWord" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/14 09:49:13
            UPDATE ts_user
            SET
                password = '100200',
                update_time = NOW(),
                update_by = :updateBy
            WHERE user_id = :userId;
        ]]>
    </database>
</sqlMap>