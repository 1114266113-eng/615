<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ADP_Resource">



    <database id="getResourceList" description="" >
        <![CDATA[
            SELECT
                id ,
                belongto ,
                resource_name,
                resource_type,
                sequence,            
                iconcls,              
                is_link,
                component_path,
                resource_code,
                text
            FROM ts_resource
            WHERE is_hide = 0
            #if($P.belongto and $P.belongto != "")
                AND belongto = :belongto
            #end
            #if($P.resourceType and $P.resourceType != "")
                AND resource_type = :resourceType
            #end
        ]]>
    </database>
    
    <database id="listByRoleList" description="根据角色标识获取资源" >
        <![CDATA[
            SELECT
                r.id ,
                 r.belongto ,
                 r.resource_name,
                 r.resource_type,
                 r.sequence,            
                 r.iconcls,              
                 r.is_link,
                 r.component_path,
                 r.resource_code,
                 r.text
            FROM ts_resource r
            INNER JOIN ts_role_resource rr ON r.id = rr.resource_id
            WHERE rr.role_code in (:roles)
            and r.is_hide = 0
        ]]>
    </database>
    
    
    <database id="insertRoleResources" description="新增角色资源关联关系" >
        <![CDATA[
            INSERT INTO ts_role_resource (    
                role_code,
               resourceId
            ) VALUES (
                :roleCode,
                :id  
            )
        ]]>
    </database>
    
    
    <database id="deleteRoleResourcesByResourceId" description="根据资源Id删除对应的角色关联关系" >
        <![CDATA[
             DELETE FROM ts_role_resource
            WHERE id = :resourceId
        ]]>
    </database>
    

    <database id="getResourceById" description="" >
        <![CDATA[
            SELECT
              id ,
              belongto ,
              resource_name,
              resource_type,
              sequence,            
              iconcls,              
              is_link,
              component_path,
              resource_code,
              text
            FROM ts_resource
            WHERE id = :resourceId
        ]]>
    </database>

    <database id="createResource" description="" >
        <![CDATA[
            INSERT INTO ts_resource (
               id ,
               belongto ,
               resource_name,
               resource_type,
               sequence,            
               iconcls,              
               is_link,
               component_path,
               resource_code,
               text
            ) VALUES (
                :resourceId,
                :parentId,
                :resourceName,
                :resourceType,
                :sequence,
                :iconcls,
                :isLink,
                :componentPath,
                :resourceCode,
                :text
            )
        ]]>
    </database>
    <database id="updateResource" description="" >
        <![CDATA[
            UPDATE ts_resource
            SET
                belongto = :parentPath,
                resource_name = :name,
                resource_type = :resourceType,
                sequence = :sort,
                iconcls = :icon,
                is_link = :link,
                component_path = :component,
                resource_code = :path,
                text = :title
            WHERE id = :resourceId
        ]]>
    </database>

    <database id="deleteResource" description="" >
        <![CDATA[
            DELETE FROM ts_resource
            WHERE id = :resourceId
        ]]>
    </database>
     <database id="getPermissionListByUserId" description="" >
        <![CDATA[
         SELECT DISTINCT
    rs.id ,
    rs.resource_code,
    rs.resource_name,
    rs.resource_type,
    rs.component_path,
    rs.iconcls,
    rs.sequence,
    rs.belongto ,
    rs.text,
    rs.is_hide,
    rs.is_link
FROM ts_user_resource ur
INNER JOIN ts_resource rs ON ur.resource_id = rs.id
WHERE ur.user_id =:user_id
and rs.is_hide = 0
ORDER BY rs.sequence, rs.resource_code;
        ]]>
    </database>
</sqlMap>
