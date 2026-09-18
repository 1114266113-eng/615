<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectTargetAll">
    <database id="mysql"  resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="mysql和mariadb查询">
        SELECT table_name, table_comment
        FROM information_schema.tables
        WHERE table_schema = '$P.dbSchema'
        AND table_type = 'BASE TABLE'
    </database>
    <database id="oracle" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="oracle查询">
        SELECT table_name, comments AS table_comment
        FROM all_tab_comments
        WHERE owner = '$P.dbSchema'
        AND table_type = 'TABLE'
    </database>

    <!-- 达梦 DM8（与 Oracle 兼容：all_tab_comments，owner 取登录用户名大写） -->
    <database id="dm8" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="达梦查询表清单">
        SELECT table_name, comments AS table_comment
        FROM all_tab_comments
        WHERE owner = '$P.dbSchema'
        AND table_type = 'TABLE'
    </database>

    <database id="postgresql" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="postgresql查询">
<!--        SELECT tablename AS table_name,-->
<!--        COALESCE(obj_description(c.oid), '') AS table_comment-->
<!--        FROM pg_catalog.pg_tables t-->
<!--        JOIN pg_class c ON t.tablename = c.relname-->
<!--        WHERE t.schemaname = '$P.dbSchema'-->
<!--        AND c.relkind = 'r'-->
<!--        AND obj_description(c.oid) IS NOT NULL-->
<!--        AND obj_description(c.oid) != ''-->

        SELECT 1;
    </database>

    <database id="sqlserver" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="sqlserver查询">
        <![CDATA[
        SELECT t.name AS table_name,
        CAST(ep.value AS VARCHAR(500)) AS table_comment
        FROM $P.dbSchema.sys.tables t
        LEFT JOIN $P.dbSchema.sys.extended_properties ep
        ON ep.major_id = t.object_id
        AND ep.minor_id = 0
        AND ep.name = 'MS_Description'
         ]]>
    </database>
</sqlMap>