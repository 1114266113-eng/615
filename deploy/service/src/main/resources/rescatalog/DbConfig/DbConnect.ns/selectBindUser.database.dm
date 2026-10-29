<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DbConnect">
    <database id="selectBindUser" description="" >
        <![CDATA[
            ## 数据映射文件(database)：权限绑定人员下拉（仅返回必要字段，不含密码）
            SELECT
              u.user_id,
              u.account,
              u.user_name
            FROM
              ts_user u
            WHERE
              u.is_deleted = 0
              AND u.user_status = 1
            ORDER BY u.user_id
            
        ]]>
    </database>
</sqlMap>