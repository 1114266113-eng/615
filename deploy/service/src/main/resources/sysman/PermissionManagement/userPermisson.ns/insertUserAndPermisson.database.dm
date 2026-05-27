<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="userPermisson">
    <database id="insertUserAndPermisson" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/14 14:38:43
            INSERT INTO
              ts_user_resource (user_id, resource_id)
            VALUES
              (:user_id, :resource_id);
            
        ]]>
    </database>
</sqlMap>