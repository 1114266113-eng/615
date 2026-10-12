<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DevProject">
    <database id="deleteProject" description="" >
        <![CDATA[
            DELETE FROM
                BDST_DEV_PROJECT
            WHERE
                PROJECT_ID = :project_id
            
        ]]>
    </database>
</sqlMap>