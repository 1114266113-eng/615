<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="CleanTask">
    <database id="insertInstance" description="" >
        <![CDATA[
            ## 数据映射文件(database)，插入清洗执行实例（status=0 等待中）
            ## 注意：created_user_id / created_user_name 必须由调用方在「请求线程内」取值后显式传参。
            ## 不要写成 '$S.account' —— 提交后由线程池异步执行，异步线程取不到请求上下文会拿到空值。
            INSERT INTO
              bdst_clean_task_instance (
                instance_id,
                clean_task_id,
                task_code,
                task_name,
                source_rescatalog_id,
                target_rescatalog_id,
                status,
                trigger_type,
                stop_flag,
                estimate_total,
                created_user_id,
                created_user_name,
                creation_date
              )
            VALUES
              (
                :instance_id,
                :clean_task_id,
                :task_code,
                :task_name,
                :source_rescatalog_id,
                :target_rescatalog_id,
                '0',
                :trigger_type,
                '0',
                :estimate_total,
                :created_user_id,
                :created_user_name,
                NOW()
              )
            
        ]]>
    </database>
</sqlMap>