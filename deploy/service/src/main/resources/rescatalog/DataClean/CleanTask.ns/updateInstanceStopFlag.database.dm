<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="updateInstanceStopFlag" description="" >
        <![CDATA[
            ## 数据映射文件(database)，请求停止：置 stop_flag = 1
            ## 与内存中的取消标志「双写」：
            ##   内存态 —— 零 IO，执行器在每页边界读到即刻生效；
            ##   库态   —— 可审计、可追溯，应用重启后仍能看出"用户点过停止"。
            ## 内存态仅存活于本次 JVM，重启后失效，由 resetStaleInstance 兜底清理。
            UPDATE bdst_clean_task_instance
            SET
              stop_flag = '1'
            WHERE
              instance_id = :instance_id
            
        ]]>
    </database>
</sqlMap>