<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DevProject">
    <database id="insertProject" description="" >
        <![CDATA[
            INSERT INTO
                BDST_DEV_PROJECT (
                    PROJECT_ID,
                    PROJECT_CODE,
                    PROJECT_NAME,
                    OWNER_ID,
                    OWNER_NAME,
                    MEMO,
                    PROJECT_STATE,
                    CREATED_USER_ID,
                    CREATION_DATE,
                    LAST_UPDATED_USER_ID,
                    LAST_UPDATED_DATE
                )
            VALUES
                (
                    :project_id,
                    :project_code,
                    :project_name,
                    :owner_id,
                    :owner_name,
                    :memo,
                    :project_state,
                    '$S.account',
                    NOW(),
                    '$S.account',
                    NOW()
                )
            
        ]]>
    </database>
</sqlMap>