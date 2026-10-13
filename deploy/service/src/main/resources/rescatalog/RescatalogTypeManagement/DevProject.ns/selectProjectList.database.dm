<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DevProject">
    <database id="selectProjectList" description="" >
        <![CDATA[
            SELECT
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
            FROM
                BDST_DEV_PROJECT
            WHERE
                1=1
            #if ($P.project_name && $P.project_name != '')
                AND PROJECT_NAME LIKE CONCAT('%', :project_name, '%')
            #end
            #if ($P.project_code && $P.project_code != '')
                AND PROJECT_CODE LIKE CONCAT('%', :project_code, '%')
            #end
            #if ($P.project_state && $P.project_state != '')
                AND PROJECT_STATE = :project_state
            #end
            ORDER BY LAST_UPDATED_DATE DESC
            
        ]]>
    </database>
</sqlMap>