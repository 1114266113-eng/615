<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DevProject">
    <database id="insertProjectUser" description="" >
        <![CDATA[
            INSERT INTO BDST_DEV_PROJECT_USER (ID, PROJECT_ID, USER_ID, CREATED_USER_ID, CREATION_DATE)
            VALUES ('#idLong()', :project_id, :user_id, '$S.account', NOW())
            
        ]]>
    </database>
</sqlMap>