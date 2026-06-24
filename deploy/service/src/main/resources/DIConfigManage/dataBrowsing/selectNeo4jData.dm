<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectNeo4jData">

	<!-- 查询节点数据 -->
	<neo4j id="select_n" resultMap="java.util.HashMap"  persistenceUnit="$P.persistenceUnit" description="根据节点名称查询x层关系的节点">
		<![CDATA[
        #if ($P.name && $P.name != '')
            MATCH (n:$P.label {name: '$P.name'})
            OPTIONAL MATCH (n)-[*1..$P.count]-(related)
            WITH n,
                 COLLECT(DISTINCT n) +
                 [rel IN COLLECT(DISTINCT related) WHERE rel IS NOT NULL] AS allNodes
            UNWIND allNodes AS node
            WITH DISTINCT node
            RETURN
              elementId(node) AS identity,
              labels(node) AS labels,
              properties(node) AS properties,
              elementId(node) AS elementId
            ORDER BY identity
        #else
            MATCH (n:$P.label)
            OPTIONAL MATCH (n)-[*1..$P.count]-(related)
            WITH n,
                 COLLECT(DISTINCT n) +
                 [rel IN COLLECT(DISTINCT related) WHERE rel IS NOT NULL] AS allNodes
            UNWIND allNodes AS node
            WITH DISTINCT node
            RETURN
              elementId(node) AS identity,
              labels(node) AS labels,
              properties(node) AS properties,
              elementId(node) AS elementId
            ORDER BY identity
        #end
    ]]>
	</neo4j>

	<!-- 查询关系数据 -->
	<neo4j id="select_r" resultMap="java.util.HashMap"  persistenceUnit="$P.persistenceUnit" description="根据节点名称查询x层关系的数据">
		<![CDATA[
        #if ($P.name && $P.name != '')
            MATCH path = (n:$P.label {name: '$P.name'})-[*1..$P.count]-(related)
            UNWIND relationships(path) AS rel
            WITH DISTINCT rel
            RETURN
              elementId(rel) AS identity,
              elementId(startNode(rel)) AS start,
              elementId(endNode(rel)) AS end,
              type(rel) AS type,
              properties(rel) AS properties,
              elementId(rel) AS elementId,
              elementId(startNode(rel)) AS startNodeElementId,
              elementId(endNode(rel)) AS endNodeElementId
            ORDER BY identity
        #else
            MATCH path = (n:$P.label)-[*1..$P.count]-(related)
            UNWIND relationships(path) AS rel
            WITH DISTINCT rel
            RETURN
              elementId(rel) AS identity,
              elementId(startNode(rel)) AS start,
              elementId(endNode(rel)) AS end,
              type(rel) AS type,
              properties(rel) AS properties,
              elementId(rel) AS elementId,
              elementId(startNode(rel)) AS startNodeElementId,
              elementId(endNode(rel)) AS endNodeElementId
            ORDER BY identity
        #end
    ]]>
	</neo4j>

	<!-- 组合查询 - 根据count动态返回x层关系数据 -->
	<data id="getDatas" resultMap="java.util.HashMap"  persistenceUnit="$P.persistenceUnit" description="查询具备x层关系的节点（x由count参数控制）">
		<![CDATA[
        {
            "nodes":$Q.object("selectNeo4jData.select_n"),
            "links":$Q.object("selectNeo4jData.select_r")
        }
    ]]>
	</data>
	<neo4j id="getAllLabelsWithCount" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="查询所有标签及其节点数量">
		<![CDATA[
        MATCH (n)
        WITH labels(n) AS labels
        UNWIND labels AS label
        RETURN label, COUNT(*) AS count
        ORDER BY count DESC
    ]]>
	</neo4j>
</sqlMap>