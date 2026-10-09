<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="insertApiTask" description="" >
        <![CDATA[
            ## 数据映射文件(database)
            INSERT INTO BDST_API_TASK (
                TASK_ID, API_ID, TASK_STATE, REQUEST_PARAM, FILE_PATH, ROW_COUNT,
                START_TIME, END_TIME, ERROR_MSG, CREATED_USER_ID, CREATION_DATE
            ) VALUES (
                :task_id, :api_id, :task_state, :request_param, NULL, NULL,
                :start_time, NULL, NULL, :created_user_id, :creation_date
            )
            
        ]]>
    </database>
</sqlMap>