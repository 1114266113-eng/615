<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectTableColumns">
    <!-- MySQL / MariaDB -->
    <database id="mysql" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="mysql和mariadb查询表字段">
        SELECT
        column_name AS COLUMN_NAME,
        data_type AS DATA_TYPE,
        CASE
        WHEN data_type IN ('varchar', 'char', 'tinytext', 'text', 'mediumtext', 'longtext', 'enum', 'set')
        THEN character_maximum_length
        WHEN data_type IN ('tinyint', 'smallint', 'mediumint', 'int', 'bigint', 'float', 'double', 'decimal', 'numeric')
        THEN numeric_precision
        ELSE NULL
        END AS DATA_LENGTH,
        numeric_scale AS SCALE,
        column_comment AS COLUMN_COMMENT
        FROM information_schema.`COLUMNS`
        WHERE table_schema = '$P.dbSchema'
        AND table_name = '$P.tableName'
        ORDER BY ordinal_position
    </database>

    <!-- Oracle -->
    <database id="oracle" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="oracle查询表字段">
        SELECT
        a.column_name AS COLUMN_NAME,
        a.data_type AS DATA_TYPE,
        a.data_length AS DATA_LENGTH,
        a.data_scale AS SCALE,
        b.comments AS COLUMN_COMMENT
        FROM all_tab_columns a
        LEFT JOIN all_col_comments b
        ON a.owner = b.owner
        AND a.table_name = b.table_name
        AND a.column_name = b.column_name
        -- 注意：Oracle 的 owner 是「用户(schema)」，而 $P.dbSchema 存的是服务名(供拼接 JDBC URL)，
        --      两者语义不同，因此此处使用由 Java 侧传入的 $P.owner（登录用户名大写）
        WHERE a.owner = UPPER('$P.owner')
        AND a.table_name = UPPER('$P.tableName')
        ORDER BY a.column_id
    </database>

    <!-- PostgreSQL：numeric 的精度/小数位取自 atttypmod（低 16 位是小数位），故 DATA_LENGTH 用 >> 16、SCALE 用 & 65535。
         位运算 & 必须写在 CDATA 内，直接写在 XML 文本里会导致解析失败 -->
    <database id="postgresql" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="postgresql查询表字段">
        <![CDATA[
        SELECT
        a.attname AS COLUMN_NAME,
        pg_catalog.format_type(a.atttypid, a.atttypmod) AS DATA_TYPE,
        CASE
        WHEN pg_catalog.format_type(a.atttypid, a.atttypmod) IN ('character varying', 'character', 'text')
        THEN a.atttypmod - 4
        WHEN pg_catalog.format_type(a.atttypid, a.atttypmod) IN ('numeric', 'decimal')
        THEN (a.atttypmod - 4) >> 16
        ELSE NULL
        END AS DATA_LENGTH,
        CASE
        WHEN pg_catalog.format_type(a.atttypid, a.atttypmod) IN ('numeric', 'decimal')
        THEN (a.atttypmod - 4) & 65535
        ELSE NULL
        END AS SCALE,
        pg_catalog.col_description(a.attrelid, a.attnum) AS COLUMN_COMMENT
        FROM pg_catalog.pg_attribute a
        JOIN pg_catalog.pg_class c ON a.attrelid = c.oid
        JOIN pg_catalog.pg_namespace n ON c.relnamespace = n.oid
        WHERE n.nspname = '$P.dbSchema'
        AND c.relname = '$P.tableName'
        AND a.attnum > 0
        AND NOT a.attisdropped
        ORDER BY a.attnum
        ]]>
    </database>

    <!-- SQL Server -->
    <database id="sqlserver" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="sqlserver查询表字段">
        <![CDATA[
        SELECT
            c.name AS COLUMN_NAME,
            t.name AS DATA_TYPE,
            c.max_length AS DATA_LENGTH,
            c.scale AS SCALE,
            CAST(ep.value AS VARCHAR(500)) AS COLUMN_COMMENT
        FROM $P.dbSchema.sys.tables tbl
        JOIN $P.dbSchema.sys.columns c ON tbl.object_id = c.object_id
        LEFT JOIN $P.dbSchema.sys.types t ON c.user_type_id = t.user_type_id
        LEFT JOIN $P.dbSchema.sys.extended_properties ep
            ON ep.major_id = c.object_id
            AND ep.minor_id = c.column_id
            AND ep.name = 'MS_Description'
        WHERE tbl.name = '$P.tableName'
        ORDER BY c.column_id
        ]]>
    </database>

    <!-- 达梦 DM8（与 Oracle 兼容：ALL_TAB_COLUMNS / ALL_COL_COMMENTS，owner 取登录用户名大写） -->
    <database id="dm8" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="达梦查询表字段">
        SELECT
        a.column_name AS COLUMN_NAME,
        a.data_type AS DATA_TYPE,
        a.data_length AS DATA_LENGTH,
        a.data_scale AS SCALE,
        b.comments AS COLUMN_COMMENT
        FROM all_tab_columns a
        LEFT JOIN all_col_comments b
        ON a.owner = b.owner
        AND a.table_name = b.table_name
        AND a.column_name = b.column_name
        WHERE a.owner = UPPER('$P.owner')
        AND a.table_name = UPPER('$P.tableName')
        ORDER BY a.column_id
    </database>

    <!-- 人大金仓 KingbaseES（与 PostgreSQL 兼容：pg_catalog）。numeric 的精度/小数位同 PG：
         DATA_LENGTH 用 (atttypmod - 4) >> 16、SCALE 用 (atttypmod - 4) & 65535；& 必须置于 CDATA 内 -->
    <database id="kingbase" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="人大金仓查询表字段">
        <![CDATA[
        SELECT
        a.attname AS COLUMN_NAME,
        pg_catalog.format_type(a.atttypid, a.atttypmod) AS DATA_TYPE,
        CASE
        WHEN pg_catalog.format_type(a.atttypid, a.atttypmod) IN ('character varying', 'character', 'text')
        THEN a.atttypmod - 4
        WHEN pg_catalog.format_type(a.atttypid, a.atttypmod) IN ('numeric', 'decimal')
        THEN (a.atttypmod - 4) >> 16
        ELSE NULL
        END AS DATA_LENGTH,
        CASE
        WHEN pg_catalog.format_type(a.atttypid, a.atttypmod) IN ('numeric', 'decimal')
        THEN (a.atttypmod - 4) & 65535
        ELSE NULL
        END AS SCALE,
        pg_catalog.col_description(a.attrelid, a.attnum) AS COLUMN_COMMENT
        FROM pg_catalog.pg_attribute a
        JOIN pg_catalog.pg_class c ON a.attrelid = c.oid
        JOIN pg_catalog.pg_namespace n ON c.relnamespace = n.oid
        WHERE n.nspname = '$P.dbSchema'
        AND c.relname = '$P.tableName'
        AND a.attnum > 0
        AND NOT a.attisdropped
        ORDER BY a.attnum
        ]]>
    </database>

    <database id="count" resultMap="java.util.Map" persistenceUnit="$P.persistenceUnit" description="查询条数">
        <![CDATA[
    SELECT COUNT(*) FROM $P.tableName $P.whereClause
          ]]>
    </database>

    <database id="sql" resultMap="java.util.Map" persistenceUnit="$P.persistenceUnit" beforeReturn="com.sunsheen.hearken.dev.service.utilcom.UpperToLowerCaseComponent" description="查询数据通用">
       $P.sql
    </database>
</sqlMap>