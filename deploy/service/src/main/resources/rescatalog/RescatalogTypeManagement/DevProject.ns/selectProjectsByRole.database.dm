<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DevProject">
    <database id="selectProjectsByRole" description="" >
        <![CDATA[
            SELECT PROJECT_ID FROM BDST_DEV_PROJECT_ROLE WHERE ROLE_CODE = :role_code
            
        ]]>
    </database>
</sqlMap>