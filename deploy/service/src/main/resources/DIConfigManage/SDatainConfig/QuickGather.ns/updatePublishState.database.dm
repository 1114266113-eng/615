<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="QuickGather">
    <database id="updatePublishState" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 快速采集任务：发布/下架（限定仅操作快速采集任务，防误改普通任务）
            UPDATE
              bdst_in_db_config
            SET
              publish_state = :publish_state
            WHERE
              in_db_config_id = :in_db_config_id
              AND gather_type = '1'
            
        ]]>
    </database>
</sqlMap>