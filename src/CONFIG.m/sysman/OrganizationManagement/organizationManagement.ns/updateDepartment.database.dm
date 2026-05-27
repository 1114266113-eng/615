<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="organizationManagement">
    <database id="updateDepartment" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/20 09:50:02
            UPDATE ts_department
            SET
              grade = :grade,
              iconcls = :iconcls,
              memo = :memo,
              sequence = :sequence,
              text = :text,
              address = :address,
              email = :email,
              tel = :tel,
              update_time = now()
            WHERE
              id = :id
        ]]>
    </database>
</sqlMap>