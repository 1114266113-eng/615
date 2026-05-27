<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="userManagement">
    <database id="updateUserPassWord" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/14 09:49:13
            UPDATE ts_user
            SET
                password = :password,
                update_time = NOW(),
                update_by = :update_by
            WHERE user_id = :user_id;
        ]]>
    </database>
</sqlMap>