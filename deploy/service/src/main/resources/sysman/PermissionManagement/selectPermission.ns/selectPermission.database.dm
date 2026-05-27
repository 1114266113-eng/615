<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectPermission">
    <database id="selectPermission" description="" >
        <![CDATA[
            SELECT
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
            FROM
              ts_resource
              ORDER BY grade ASC, sequence ASC
        ]]>
    </database>
</sqlMap>