<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="updateInstanceRunning" description="" >
        <![CDATA[
            ## 数据映射文件(database)，实例置为运行中（status=1）
            ## 在异步线程真正开始执行时调用；同时回填源/目标物理表名与估算总行数。
            ## estimate_total 来自 information_schema.TABLES.TABLE_ROWS（估算值），为进度百分比的分母。
            UPDATE bdst_clean_task_instance
            SET
              status = '1',
              start_time = NOW(),
              source_table = :source_table,
              target_table = :target_table,
              estimate_total = :estimate_total,
              heartbeat_time = NOW()
            WHERE
              instance_id = :instance_id
            
        ]]>
    </database>
</sqlMap>