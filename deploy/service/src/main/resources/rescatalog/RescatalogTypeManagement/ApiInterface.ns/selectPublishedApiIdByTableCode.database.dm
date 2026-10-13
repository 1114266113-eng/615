<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="selectPublishedApiIdByTableCode" description="" >
        <![CDATA[
            ## 数据映射文件(database)
            SELECT API_ID
            FROM BDST_API_INTERFACE
            WHERE UPPER(TABLE_CODE) = UPPER(:table_code)
              AND PUBLISH_STATE = '20'
            #if ($P.data_layer && $P.data_layer != '')
                AND UPPER(DATA_LAYER) = UPPER(:data_layer)
            #end
            ORDER BY CREATION_DATE DESC
            
        ]]>
    </database>
</sqlMap>