<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DevProject">
    <database id="updateProjectState" description="" >
        <![CDATA[
            UPDATE
                BDST_DEV_PROJECT
            SET
                PROJECT_STATE = :project_state,
                LAST_UPDATED_USER_ID = '$S.account',
                LAST_UPDATED_DATE = NOW()
            WHERE
                PROJECT_ID = :project_id
            
        ]]>
    </database>
</sqlMap>