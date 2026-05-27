<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="userManagement">
    <database id="updateEnable" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/19 09:57:28
            UPDATE ts_user
            SET
              user_status = :user_status,
              update_by = :update_by,
              update_time = NOW()
            WHERE
              user_id = :user_id
            
        ]]>
    </database>
</sqlMap>