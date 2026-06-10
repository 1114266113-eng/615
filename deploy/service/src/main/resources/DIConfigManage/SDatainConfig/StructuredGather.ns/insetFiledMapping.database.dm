<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="StructuredGather">
    <database id="insetFiledMapping" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/10 15:05:09
            INSERT INTO
              bdst_in_db_fieldmapping (
                in_config_fieldmapping_id,
                in_db_config_id,
                source_field,
                target_field,
                source_field_name,
                target_field_name,
                source_field_type,
                source_field_length,
                target_field_type,
                target_field_length,
                creation_date
              )
            VALUES
              (
                '#idLong()',
                :in_db_config_id,
                :source_field,
                :target_field,
                :source_field_name,
                :target_field_name,
                :source_field_type,
                :source_field_length,
                :target_field_type,
                :target_field_length,
                now()
              )
        ]]>
    </database>
</sqlMap>