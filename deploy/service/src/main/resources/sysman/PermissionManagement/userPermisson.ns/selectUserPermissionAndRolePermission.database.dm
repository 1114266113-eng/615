<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="userPermisson">
    <database id="selectUserPermissionAndRolePermission" description="" >
        <![CDATA[
            -- 查询用户的所有权限（角色权限 + 直接权限）
            
            SELECT DISTINCT
                id,
                resource_code,
                resource_name,
                resource_type,
                'FROM_ROLE' AS source_type
            FROM (
            
                SELECT DISTINCT 
                    rs.id,
                    rs.resource_code,
                    rs.resource_name,
                    rs.resource_type
                FROM ts_user u
                INNER JOIN ts_user_role ur ON u.user_id = ur.user_id
                INNER JOIN ts_role r ON ur.role_id = r.role_id
                INNER JOIN ts_role_resource rr ON r.role_code = rr.role_code
                INNER JOIN ts_resource rs ON rr.resource_id = rs.id
                WHERE u.user_id = :user_id
                UNION
                SELECT DISTINCT 
                    rs.id,
                    rs.resource_code,
                    rs.resource_name,
                    rs.resource_type
                FROM ts_user_resource ur
                INNER JOIN ts_resource rs ON ur.resource_id = rs.id
                WHERE ur.user_id = :user_id
            ) AS all_permissions
            ORDER BY resource_code;
        ]]>
    </database>
</sqlMap>