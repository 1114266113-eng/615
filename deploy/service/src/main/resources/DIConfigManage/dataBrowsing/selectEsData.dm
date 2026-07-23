<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectEsData">
    <elasticsearch id="esSelectByDsl" method="post" resultMap="java.util.HashMap"
                   interface="$P.url" persistenceUnit="$P.persistenceUnit"
                   description="es通过dsl查询">
        <return-scalar column="id" filed="id1"/>
        <![CDATA[
$P.dsl
]]>
    </elasticsearch>

    <!-- 查询所有索引 - 使用GET方式 -->
    <elasticsearch id="esCatIndices" method="get" interface="$P.url" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="获取Elasticsearch所有索引列表">
        <![CDATA[
    ]]>
    </elasticsearch>
    <!-- 查询指定索引的映射信息（字段信息） -->
    <elasticsearch id="esGetMapping" method="get" interface="http://$P.ip:$P.port/$P.indexName/_mapping" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="获取Elasticsearch索引字段信息">
        <![CDATA[
    ]]>
    </elasticsearch>
    <elasticsearch id="getCount" method="get" interface="http://$P.ip:$P.port/$P.indexName/_count" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="获取Elasticsearch索引字段信息">
        <![CDATA[
    ]]>
    </elasticsearch>
</sqlMap>