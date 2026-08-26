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
</sqlMap>