<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="organizationManagement">
    <database id="selectDepartment" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/14 11:07:38
            SELECT
                id,
                belongto,
                text,
                tel,
                email,
                sequence,
                memo,
                enable
            FROM ts_department
            WHERE 1=1
            #if ($P.text && $P.text != '')
                AND text LIKE CONCAT('%', :text, '%')
            #end
            #if ($P.belongto && $P.belongto != '')
                AND belongto =:belongto
            #end
            #if ($P.email && $P.email != '')
                 AND email LIKE CONCAT('%', :email, '%')
            #end
            #if ($P.tel && $P.tel != '')
                AND tel LIKE CONCAT('%', :tel, '%')
            #end
            #if ($P.memo && $P.memo != '')
                AND memo LIKE CONCAT('%', :memo, '%')
            #end
            #if ($P.address && $P.address != '')
                AND address LIKE CONCAT('%', :address, '%')
            #end
            
            ORDER BY grade ASC
             
        ]]>
    </database>
</sqlMap>