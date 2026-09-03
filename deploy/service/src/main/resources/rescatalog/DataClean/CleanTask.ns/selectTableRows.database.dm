<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="selectTableRows" description="" >
        <![CDATA[
            ## 数据映射文件(database)，取表估算行数（information_schema.TABLES.TABLE_ROWS）
            ## 用途：进度百分比的分母。读元数据不扫表，零额外开销、提交瞬间即可拿到。
            ## 注意：InnoDB 下 TABLE_ROWS 是采样估算值，误差可能较大，故 UI 上百分比需标注「约」，
            ## 并始终同时展示精确的 processed_count；执行结束时用真实行数把进度修正为 100。
            ## 取不到时返回 0，调用方据此降级为「只展示已处理行数、不展示百分比」。
            SELECT
              IFNULL(MAX(TABLE_ROWS), 0) AS table_rows
            FROM
              information_schema.TABLES
            WHERE
              TABLE_SCHEMA = :table_schema
              AND TABLE_NAME = :table_name
            
        ]]>
    </database>
</sqlMap>
