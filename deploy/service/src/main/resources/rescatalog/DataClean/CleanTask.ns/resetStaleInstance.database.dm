<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="resetStaleInstance" description="" >
        <![CDATA[
            ## 数据映射文件(database)，启动时清理僵尸实例
            ## 进程被 kill 或应用重启后，库里会残留 status='0'/'1' 却已无人推进的实例，
            ## 若不处理会永久停留在「正在执行」分类里。启动时统一置为失败。
            ## 这是预期行为（不是 bug）：正常重启会把上次未跑完的实例标记为失败。
            UPDATE bdst_clean_task_instance
            SET
              status = '3',
              end_time = NOW(),
              error_msg = '应用重启，执行中断'
            WHERE
              status IN ('0', '1')
            
        ]]>
    </database>
</sqlMap>