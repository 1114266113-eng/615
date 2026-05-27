<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="menuManagement">
    <database id="updateMenu" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/18 14:32:41
            UPDATE ts_resource
            SET
              component_path = :component_path,
              resource_code = :resource_code,
              belongto = :belongto,
              resource_name = :resource_name,
              resource_type = :resource_type,
              sequence = :sequence,
              iconcls = :iconcls,
              is_hide = :is_hide,
              is_link = :is_link,
              text = :text,
              grade = :grade
            WHERE
              id = :id
        ]]>
    </database>
</sqlMap>