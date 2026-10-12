<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DevProject">
    <database id="updateProject" description="" >
        <![CDATA[
            UPDATE
                BDST_DEV_PROJECT
            SET
                PROJECT_CODE = :project_code,
                PROJECT_NAME = :project_name,
                OWNER_ID = :owner_id,
                OWNER_NAME = :owner_name,
                MEMO = :memo,
                PROJECT_STATE = :project_state,
                LAST_UPDATED_USER_ID = '$S.account',
                LAST_UPDATED_DATE = NOW()
            WHERE
                PROJECT_ID = :project_id
            
        ]]>
    </database>
</sqlMap>