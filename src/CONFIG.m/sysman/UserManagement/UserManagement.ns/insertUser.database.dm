<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="userManagement">
    <database id="insertUser" description="" >
        <![CDATA[
            INSERT INTO
              ts_user (
                user_id,
                account,
                user_name,
                password,
                user_status,
                create_by,
                create_time,
                change_password,
                is_deleted,
                phone,
                remark,
                is_network
              )
            VALUES
              (
                :user_id,
                :account,
                :user_name,
                :password,
                1,
                :create_by,
                now(),
                0,
                0,
                :phone,
                :remark,
                0
              )
        ]]>
    </database>
</sqlMap>