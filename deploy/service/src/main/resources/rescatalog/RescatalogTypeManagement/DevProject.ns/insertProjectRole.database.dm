<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DevProject">
    <database id="insertProjectRole" description="" >
        <![CDATA[
            INSERT INTO BDST_DEV_PROJECT_ROLE (ID, PROJECT_ID, ROLE_CODE, CREATED_USER_ID, CREATION_DATE)
            VALUES ('#idLong()', :project_id, :role_code, '$S.account', NOW())
            
        ]]>
    </database>
</sqlMap>