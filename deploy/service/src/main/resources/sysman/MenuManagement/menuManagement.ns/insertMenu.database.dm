<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="menuManagement">
    <database id="insertMenu" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/18 14:28:56
            INSERT INTO
              ts_resource (
                id,
                component_path,
                resource_code,
                belongto,
                resource_name,
                resource_type,
                sequence,
                iconcls,
                is_hide,
                is_link,
                text,
                grade
              )
            VALUES
              (
                :id,
                :component_path,
                :resource_code,
                :belongto,
                :resource_name,
                :resource_type,
                :sequence,
                :iconcls,
                :is_hide,
                :is_link,
                :text,
                :grade
              )
        ]]>
    </database>
</sqlMap>