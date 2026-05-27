<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Log">
    <database id="saveRecord" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/12 14:54:02
            INSERT INTO
              ts_user_record (account, user_name, content, create_time, ip, unit, log_type)
            VALUES
              (
                :account,
                :user_name,
                :content,
                now(),
                :ip,
                :unit,
                :log_type
            
              )
        ]]>
    </database>
</sqlMap>