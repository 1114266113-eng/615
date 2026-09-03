<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="updateInstanceProgress" description="" >
        <![CDATA[
            ## 数据映射文件(database)，更新执行进度
            ## 由运行器在每个批次结束时调用，运行器内部做了 1 秒时间节流（末页与结束态强制写一次），
            ## 避免小 batch_size + 大表时产生海量 UPDATE。
            ## heartbeat_time 同步刷新，用于判定僵尸实例。
            UPDATE bdst_clean_task_instance
            SET
              processed_count = :processed_count,
              passed_count = :passed_count,
              filtered_count = :filtered_count,
              failed_count = :failed_count,
              progress = :progress,
              heartbeat_time = NOW()
            WHERE
              instance_id = :instance_id
            
        ]]>
    </database>
</sqlMap>