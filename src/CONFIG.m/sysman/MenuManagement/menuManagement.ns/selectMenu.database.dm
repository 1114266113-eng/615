<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="menuManagement">
    <database id="selectMenu" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/18 14:33:25
            SELECT
              t.id,
              t.component_path,
              t.resource_code,
              t.belongto,
              t.resource_name,
              t.resource_type,
              t.sequence,
              t.iconcls,
              t.is_hide,
              t.is_link,
              t.text,
              t.grade,
              parent.text AS belongto_name   -- parent 是 ts_resource 表的别名，不是独立表
            FROM
              ts_resource t
              LEFT JOIN ts_resource parent ON t.belongto = parent.id   -- 同一个表自关联
            WHERE 1=1
              #if($P.resource_type && $P.resource_type != '')
              AND t.resource_type LIKE CONCAT('%', :resource_type, '%')
              #end
              #if($P.is_hide && $P.is_hide != '')
              AND t.is_hide = :is_hide
              #end
              #if($P.is_link && $P.is_link != '')
              AND t.is_link = :is_link
              #end
              #if($P.resource_name && $P.resource_name != '')
              AND t.resource_name = :resource_name
              #end
               #if($P.text && $P.text != '')
              AND t.text LIKE CONCAT('%', :text, '%')
              #end
              #if($P.component_path && $P.component_path != '')
              AND t.component_path LIKE CONCAT('%', :component_path, '%')
              #end
              #if($P.sequence && $P.sequence != '')
              AND t.sequence LIKE CONCAT('%', :sequence, '%')
              #end
            ORDER BY t.grade ASC, t.sequence ASC
        ]]>
    </database>
</sqlMap>