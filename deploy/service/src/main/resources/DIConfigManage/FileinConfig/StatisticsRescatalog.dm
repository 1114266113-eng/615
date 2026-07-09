<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="StatisticsRescatalog">

    <database id="select_sum" description="" resultMap="java.util.HashMap">
        <![CDATA[
            select a.rescatalog_id,a.rescatalog_name,b.dataCount from bdst_rescatalog a,
            (select rescatalog_id,sum(data_count) as dataCount from bdst_in_db_config 
            group by rescatalog_id) b
            where a.rescatalog_id = b.rescatalog_id
        ]]>
    </database>


    <database id="select" description="" resultMap="java.util.HashMap">
        <![CDATA[
            SELECT
            a.rescatalog_id,
            a.rescatalog_name,
            b.*,
            CONCAT (b.url_config, b.db_server_ip, ':', b.db_server_port) AS url,
            database_driver AS 'driver-class-name',
            db_username AS username,
            db_password AS 'password',
            a.table_code
            FROM
            bdst_rescatalog a,
            db_config_connect b
            WHERE
            a.target_connect_id = b.connect_id
            and a.rescatalog_type = '00'
        ]]>
    </database>

    <database id="selectun" description="" resultMap="java.util.HashMap">
        <![CDATA[
            select a.rescatalog_id,b.rescatalog_name,count(*) as datacount from bdst_rescatalog_file a,bdst_rescatalog b
            where a.rescatalog_id = b.rescatalog_id
            group by a.rescatalog_id,b.rescatalog_name
        ]]>
    </database>

    <database id="selectmu" description="" resultMap="java.util.HashMap">
        <![CDATA[
            select a.rescatalog_id,b.rescatalog_name,count(*) as datacount from bdst_rescatalog_file a,bdst_rescatalog b
            where a.rescatalog_id = b.rescatalog_id and a.file_type='mp4'
            group by a.rescatalog_id,b.rescatalog_name
        ]]>
    </database>

    <!-- 获取neo4j数据总数 -->
    <neo4j id="getNeo4jDataCount" description="获取neo4j数据总数" persistenceUnit='$P.system_persistenceUnit'>
        <![CDATA[
            MATCH (n)
            RETURN count(n) AS nodeCount;
        ]]>
    </neo4j>

    <!-- 获取elasticsearch数据总数 -->
    <elasticsearch id="getElasticsearchDataCount" method="get" interface="/$P.system_table_code/_count" resultMap="java.util.HashMap" description="索引文档总数" persistenceUnit='$P.system_persistenceUnit'>
		
	</elasticsearch>

    <database id="getDataBaseCount" description="获取数据库数据总数" resultMap="java.util.HashMap" persistenceUnit='hkbdstods'>
        <![CDATA[
            SELECT
            COUNT(*) AS datacount
            FROM
            $P.table_code
                   ]]>
    </database>

    <database id="getDataBaseCount1" description="获取数据库数据总数" resultMap="java.util.HashMap" persistenceUnit='hkbdstods'>
        
    </database>

    <!-- 加载标准症状列表 -->
    <neo4j id="loadStandardSymptoms" description="加载标准症状列表" persistenceUnit='$P.system_persistenceUnit'>
        <![CDATA[
            MATCH (s:症状)
            RETURN s.name AS name
            ORDER BY s.name
        ]]>
    </neo4j>
</sqlMap>
