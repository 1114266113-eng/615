<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DevProject">
    <database id="deleteProjectUser" description="" >
        <![CDATA[
            DELETE FROM BDST_DEV_PROJECT_USER WHERE USER_ID = :user_id
            
        ]]>
    </database>
</sqlMap>