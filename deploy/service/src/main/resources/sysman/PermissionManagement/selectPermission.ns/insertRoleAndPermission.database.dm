<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectPermission">
    <database id="insertRoleAndPermission" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/14 14:36:42
             
                        INSERT INTO ts_role_resource (
                            resource_id,
                            role_code 
                        ) VALUES (
                            :resource_id,
                            :role_code
                        )
                  
        ]]>
    </database>
</sqlMap>