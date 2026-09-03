<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="updateLogInstanceId" description="" >
        <![CDATA[
            ## 数据映射文件(database)，把 instance_id 回填到执行日志
            ## 日志与实例一一关联（同一 UUID）：日志表长期保留（删任务不删日志），
            ## 实例表可被定期清理，二者通过 instance_id 互查。
            UPDATE bdst_clean_task_log
            SET
              instance_id = :instance_id
            WHERE
              log_id = :log_id
            
        ]]>
    </database>
</sqlMap>