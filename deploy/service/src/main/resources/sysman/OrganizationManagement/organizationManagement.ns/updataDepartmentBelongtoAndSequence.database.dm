<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="organizationManagement">
    <database id="updataDepartmentBelongtoAndSequence" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/20 14:06:46
            UPDATE ts_department
            SET
              belongto = :belongto,
              update_time = now()
            WHERE
              id = :id
        ]]>
    </database>
</sqlMap>