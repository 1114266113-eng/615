<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DevProject">
    <database id="deleteProjectRole" description="" >
        <![CDATA[
            DELETE FROM BDST_DEV_PROJECT_ROLE WHERE ROLE_CODE = :role_code
            
        ]]>
    </database>
</sqlMap>