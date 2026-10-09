<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="updateApiTaskFailed" description="" >
        <![CDATA[
            ## 数据映射文件(database)
            UPDATE BDST_API_TASK SET
                TASK_STATE = 'failed',
                ERROR_MSG = :error_msg,
                END_TIME = :end_time
            WHERE TASK_ID = :task_id
            
        ]]>
    </database>
</sqlMap>