<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="userManagement">
    <database id="updateUser" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/19 09:44:21
            UPDATE ts_user
            SET
              account = :account,
              user_name = :user_name,
              password = :password,
              update_by = :update_by,
              update_time = now(),
              phone = :phone,
              remark = :remark
            WHERE
              user_id = :user_id
        ]]>
    </database>
</sqlMap>