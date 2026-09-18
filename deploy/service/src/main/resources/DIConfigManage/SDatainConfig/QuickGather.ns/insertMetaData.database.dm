<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="QuickGather">
    <database id="insertMetaData" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 快速创建采集任务：新增元数据（主键与序号由调用方指定，便于回写关联表）
            ## metadata_state 固定 '20'（已启用）：快速采集是「创建即发布」，资料集已由 RescatalogRecord.insertrescatalog 置为 state='20'，
            ## 元数据必须同为已启用，否则采集配置、数据推送等按「只使用已启用元数据」口径读取的链路会取不到字段
            INSERT INTO
              bdst_metadata (
                metadata_id,
                metadata_state,
                metadata_code,
                metadata_name,
                metadata_name_en,
                name_item,
                metadata_type,
                data_type,
                data_length,
                data_scale,
                metadata_seq,
                metadata_memo,
                source_table,
                source_system,
                created_user_id,
                created_user_name,
                creation_date,
                metadata_type_id
              )
            VALUES
              (
                :metadata_id,
                '20',
                :metadata_code,
                :metadata_name,
                :metadata_name_en,
                :name_item,
                :metadata_type,
                :data_type,
                :data_length,
                :data_scale,
                :metadata_seq,
                :metadata_memo,
                :source_table,
                :source_system,
                '$S.account',
                '$S.name',
                now(),
                :metadata_type_id
              )
            
        ]]>
    </database>
</sqlMap>