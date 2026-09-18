<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="QuickGather">
    <database id="updatePublishState" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 采集任务：上线/下线（快速采集与普通结构化采集通用）
            UPDATE
              bdst_in_db_config
            SET
              publish_state = :publish_state
            WHERE
              in_db_config_id = :in_db_config_id
            
        ]]>
    </database>
</sqlMap>