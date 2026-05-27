<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="organizationManagement">
    <database id="insertDepartment" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/19 15:31:51
            INSERT INTO
              ts_department (
                belongto,
                memo,
                sequence,
                text,
                address,
                email,
                tel,
                operator_time,
                enable
              )
            VALUES
              (
                :belongto,
                :memo,
                :sequence,
                :text,
                :address,
                :email,
                :tel,
                now(),
                1
              )
        ]]>
    </database>
</sqlMap>