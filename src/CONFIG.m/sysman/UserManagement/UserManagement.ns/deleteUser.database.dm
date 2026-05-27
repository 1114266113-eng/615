<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="userManagement">
    <database id="deleteUser" description="" >
        <![CDATA[
            UPDATE ts_user
            SET
              is_deleted = 1,
              update_by = :update_by,
              update_time = NOW()
            WHERE
              user_id = :user_id
        ]]>
    </database>
</sqlMap>