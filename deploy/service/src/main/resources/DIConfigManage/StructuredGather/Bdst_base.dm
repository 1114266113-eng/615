<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Bdst_base">
    <database id="update_data_count" description="更新数据量">
        <![CDATA[
            update bdst_rescatalog set data_count = :success_data_count,
            collection_time = now()
            where rescatalog_id = :rescatalog_id
        ]]>
    </database>

    <database id="insert_data" description="插入数据" persistenceUnit='$P.system_persistenceUnit'>
         
    </database>

    <database id="execute_clean" description="数据清理执行动态SQL(透传DELETE)" persistenceUnit='$P.system_persistenceUnit'>
         
    </database>

    <database id="insert_record_data" description="插入记录数据">
        <![CDATA[
            insert into bdst_in_config_record
        (bdst_in_config_record_id,bdst_in_config_id,data_count,date_time,created_user_name,created_user_id)
        values
        (:bdst_in_config_record_id,:in_db_config_id,:data_count,now(),:username,:user_id)
        ]]>
    </database>

    <database id="update_record_data" description="采集结束，更新记录数据">
        <![CDATA[
            update bdst_in_config_record set success_data_count = :success_data_count,
            duration_time = (UNIX_TIMESTAMP(NOW()) * 1000 - UNIX_TIMESTAMP(date_time) * 1000) 
            where bdst_in_config_record_id = :bdst_in_config_record_id
        ]]>
    </database>

    <database id="select_count" description="获取表的总数据量" persistenceUnit='$P.system_persistenceUnit'>
        <![CDATA[
            SELECT
            COUNT(*) AS count
        FROM $P.table_name
        ]]>
    </database>

    <!-- ==================== 增量采集 ==================== -->

    <database id="select_count_where" description="按增量条件获取表的数据量（与源查询同条件，保证进度分母准确）" persistenceUnit='$P.system_persistenceUnit'>
        <![CDATA[
            ## $P.incremental_field 由调用方传入【已按源库方言引用】的字段名（如 MySQL `f`、Oracle/PG/达梦/金仓 "f"）
            SELECT
            COUNT(*) AS count
        FROM $P.table_name
        WHERE $P.incremental_field > :incremental_value
        ]]>
    </database>

    <database id="update_incremental_value" description="推进增量水位：水位值非空才覆盖水位（空则保持原值），始终刷新增量执行时间">
        <![CDATA[
            ## 不依赖 $P 条件：NULLIF(值,'') 为空时返回 NULL，COALESCE 回退到原 incremental_value
            UPDATE bdst_in_db_config
            SET incremental_value = COALESCE(NULLIF(:incremental_value, ''), incremental_value),
                incremental_time = now()
            WHERE in_db_config_id = :in_db_config_id
        ]]>
    </database>

    <database id="reset_incremental_value" description="重置增量水位与增量执行时间（增量开关或增量字段变更时调用）">
        <![CDATA[
            UPDATE bdst_in_db_config
            SET incremental_value = NULL,
                incremental_time = NULL
            WHERE in_db_config_id = :in_db_config_id
        ]]>
    </database>
</sqlMap>