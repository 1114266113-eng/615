<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectPermission">
    <database id="selectPermisssionByRole" description="" >
        <![CDATA[
             SELECT
                            r.id,
                            r.belongto,
                            r.resource_name,
                            r.resource_code,
                            r.component_path, 
                            r.text,
                            r.iconcls,
                            r.is_hide,
                            r.resource_type,
                            r.sequence,
                            r.is_link
                        FROM ts_resource r
                        INNER JOIN ts_role_resource rr ON r.id = rr.resource_id
                        WHERE rr.role_code  =:roles
                        ORDER BY r.sequence ASC
        ]]>
    </database>
</sqlMap>