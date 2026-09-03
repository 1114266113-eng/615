<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="updateInstanceFinish" description="" >
        <![CDATA[
            ## 数据映射文件(database)，实例结束态
            ## status：2成功 / 3失败 / 4已停止（用户主动停止，优雅收尾）
            ## 结束时用真实的 processed_count 把 progress 修正为 100（成功场景）。
            UPDATE bdst_clean_task_instance
            SET
              status = :status,
              end_time = NOW(),
              duration_ms = :duration_ms,
              processed_count = :processed_count,
              passed_count = :passed_count,
              filtered_count = :filtered_count,
              failed_count = :failed_count,
              progress = :progress,
              error_msg = :error_msg,
              heartbeat_time = NOW()
            WHERE
              instance_id = :instance_id
            
        ]]>
    </database>
</sqlMap>