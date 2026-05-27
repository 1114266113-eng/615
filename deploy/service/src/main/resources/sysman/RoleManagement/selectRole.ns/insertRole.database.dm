<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectRole">
    <database id="insertRole" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/20 09:51:02
            INSERT INTO
              ts_role (role_name, description, role_code, enable, sort, remark)
            VALUES
              (
                :role_name,
                :description,
                :role_code,
                1,
                :sort,
                :remark
              )
        ]]>
    </database>
</sqlMap>