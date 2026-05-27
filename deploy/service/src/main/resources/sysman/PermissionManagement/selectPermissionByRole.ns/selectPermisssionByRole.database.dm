<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectPermissionByRole">
    <database id="selectPermisssionByRole" description="" >
        <![CDATA[
             SELECT
                            r.resource_id,
                            r.parent_id,
                            r.resource_name,
                            r.resource_code,
                            r.component_path,
                            r.resource_type,
                            r.sort_order,
                            r.title,
                            r.icon,
                            r.show_badge,
                            r.show_text_badge,
                            r.is_hide,
                            r.is_hide_tab,
                            r.link,
                            r.is_iframe,
                            r.keep_alive,
                            r.fixed_tab,
                            r.is_in_main_container,
                            r.role_codes,
                            r.creator_id,
                            r.creator_name,
                            r.create_time,
                            r.updater_id,
                            r.updater_name,
                            r.update_time
                        FROM ts_resource r
                        INNER JOIN ts_role_resource rr ON r.resource_id = rr.resource_id
                        WHERE rr.role_code =:role_code
                        ORDER BY r.sort_order ASC, r.create_time ASC
               
        ]]>
    </database>
</sqlMap>