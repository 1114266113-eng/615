<?xml version="1.0" encoding="UTF-8"?>
<!-- DW 库表管理（DwTableManageComponent 专用）：表清单、表字段、行数。
     与 selectTargetAll.dm / selectTableColumns.dm 的区别：那两个文件面向「源库浏览」，
     owner 用 UPPER(表名) 匹配；本文件面向 DW 库自身，表名按原样精确匹配——
     本页建表使用带引号的标识符，达梦下引号标识符大小写敏感，用 UPPER 会匹配不上。
     dataId 形如「namespace.id」，框架按最后一个点切分，所以 id 不能带点号
     （DW 库固定为达梦，不需要像 selectTargetAll.dm 那样按库类型分 id）。 -->
<sqlMap namespace="dwTableManage">
    <!-- DW 库表清单：表名 + 表注释 + 字段数 -->
    <database id="tableList" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="DW库表清单（含字段数）">
        SELECT c.table_name AS table_name,
               c.comments AS table_comment,
               COUNT(a.column_name) AS column_count
        FROM all_tab_comments c
        LEFT JOIN all_tab_columns a
               ON a.owner = c.owner
              AND a.table_name = c.table_name
        WHERE c.owner = '$P.dbSchema'
          AND c.table_type = 'TABLE'
        GROUP BY c.table_name, c.comments
        ORDER BY c.table_name
    </database>

    <!-- DW 表单表字段：字段名 + 类型 + 长度 + 精度 + 是否可空 + 字段注释 -->
    <database id="columns" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="DW库表字段（含可空）">
        SELECT a.column_name AS column_name,
               a.data_type AS data_type,
               a.data_length AS data_length,
               a.data_scale AS data_scale,
               a.nullable AS nullable,
               b.comments AS column_comment
        FROM all_tab_columns a
        LEFT JOIN all_col_comments b
               ON a.owner = b.owner
              AND a.table_name = b.table_name
              AND a.column_name = b.column_name
        WHERE a.owner = UPPER('$P.dbSchema')
          AND a.table_name = '$P.tableName'
        ORDER BY a.column_id
    </database>

    <!-- 单表行数：表名带引号，与本页建表时的标识符大小写保持一致 -->
    <database id="rowCount" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="DW库单表行数">
        SELECT COUNT(*) AS row_count FROM "$P.tableName"
    </database>

    <!-- 单表分页数据：表名带引号（与 rowCount 同口径）。达梦用 ROWNUM 分页；
         附加的辅助列 "__dm_rn" 只是分页游标，由 Java 侧剔除后再返回，
         结果键名也在 Java 侧统一转小写——达梦对 a.* 展开列返回大写键名，不转小写会导致
         前端列的 prop 与数据行键名对不上 -->
    <database id="tableData" resultMap="java.util.Map" persistenceUnit="$P.persistenceUnit" description="DW库单表分页数据">
        <![CDATA[
        SELECT * FROM (
            SELECT a.*, ROWNUM AS "__dm_rn" FROM (SELECT * FROM "$P.tableName") a WHERE ROWNUM <= $P.endRow
        ) WHERE "__dm_rn" > $P.offset
        ]]>
    </database>
</sqlMap>
