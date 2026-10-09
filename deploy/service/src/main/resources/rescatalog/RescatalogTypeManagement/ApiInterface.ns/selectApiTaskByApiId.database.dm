<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ApiInterface">
    <database id="selectApiTaskByApiId" description="按接口ID查询异步任务记录">
        <![CDATA[
            SELECT task_id, api_id, task_state, request_param, file_path,
                   row_count, start_time, end_time, error_msg,
                   created_user_id, creation_date
            FROM bdst_api_task
            WHERE api_id = :api_id
            ORDER BY creation_date DESC
        ]]>
    </database>
</sqlMap>
