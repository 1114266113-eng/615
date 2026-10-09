<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="selectTargetConnectIdByTableCode" description="" >
        <![CDATA[
            ## 数据映射文件(database)
            SELECT TARGET_CONNECT_ID
            FROM BDST_RESCATALOG
            WHERE UPPER(TABLE_CODE) = UPPER(:table_code)
              AND TARGET_CONNECT_ID IS NOT NULL
              AND TARGET_CONNECT_ID <> ''
            ORDER BY LAST_UPDATED_DATE DESC
            
        ]]>
    </database>
</sqlMap>