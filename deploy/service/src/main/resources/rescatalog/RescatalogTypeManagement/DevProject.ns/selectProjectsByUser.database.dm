<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DevProject">
    <database id="selectProjectsByUser" description="" >
        <![CDATA[
            SELECT PROJECT_ID FROM BDST_DEV_PROJECT_USER WHERE USER_ID = :user_id
            
        ]]>
    </database>
</sqlMap>