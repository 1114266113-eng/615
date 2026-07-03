<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectNeo4jData">

	<!-- 查询节点数据（带总数统计的分页 - 修正版） -->
	<neo4j id="select_n" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="根据节点名称查询x层关系的节点（带总数分页）">
		<![CDATA[
        #if ($P.name && $P.name != '')
            MATCH (n:$P.label {name: '$P.name'})
            OPTIONAL MATCH (n)-[*1..$P.count]-(related)
            WITH n,
                 COLLECT(DISTINCT n) +
                 [rel IN COLLECT(DISTINCT related) WHERE rel IS NOT NULL] AS allNodes
            UNWIND allNodes AS node
            WITH DISTINCT node
            WITH COLLECT(node) AS nodeList
            // 关键修改：在 RETURN 之前处理分页
            WITH nodeList, SIZE(nodeList) AS total
            RETURN
              total,
              [node IN nodeList
                #if ($P.skip)
                  [#if ($P.limit) $P.skip..$P.skip + $P.limit #else 0..199 #end]
                #else
                  [#if ($P.limit) 0..$P.limit - 1 #else 0..199 #end]
                #end
                | {
                  identity: elementId(node),
                  labels: labels(node),
                  properties: properties(node),
                  elementId: elementId(node)
                }
              ] AS nodes
        #else
            MATCH (n:$P.label)
            OPTIONAL MATCH (n)-[*1..$P.count]-(related)
            WITH n,
                 COLLECT(DISTINCT n) +
                 [rel IN COLLECT(DISTINCT related) WHERE rel IS NOT NULL] AS allNodes
            UNWIND allNodes AS node
            WITH DISTINCT node
            WITH COLLECT(node) AS nodeList
            WITH nodeList, SIZE(nodeList) AS total
            RETURN
              total,
              [node IN nodeList
                #if ($P.skip)
                  [#if ($P.limit) $P.skip..$P.skip + $P.limit #else 0..199 #end]
                #else
                  [#if ($P.limit) 0..$P.limit - 1 #else 0..199 #end]
                #end
                | {
                  identity: elementId(node),
                  labels: labels(node),
                  properties: properties(node),
                  elementId: elementId(node)
                }
              ] AS nodes
        #end
    ]]>
	</neo4j>

	<!-- 查询关系数据（带总数统计的分页 - 修正版） -->
	<neo4j id="select_r" resultMap="java.util.HashMap"  persistenceUnit="$P.persistenceUnit" description="根据节点名称查询x层关系的数据">
		<![CDATA[
        #if ($P.name && $P.name != '')
            MATCH path = (n:$P.label {name: '$P.name'})-[*1..$P.count]-(related)
            UNWIND relationships(path) AS rel
            WITH DISTINCT rel
            WITH COLLECT(rel) AS relList
            WITH relList, SIZE(relList) AS total
            RETURN
              total,
              [rel IN relList
                #if ($P.skip)
                  [#if ($P.limit) $P.skip..$P.skip + $P.limit #else 0..199 #end]
                #else
                  [#if ($P.limit) 0..$P.limit - 1 #else 0..199 #end]
                #end
                | {
                  identity: elementId(rel),
                  start: elementId(startNode(rel)),
                  end: elementId(endNode(rel)),
                  type: type(rel),
                  properties: properties(rel),
                  elementId: elementId(rel),
                  startNodeElementId: elementId(startNode(rel)),
                  endNodeElementId: elementId(endNode(rel))
                }
              ] AS relationships
        #else
            MATCH path = (n:$P.label)-[*1..$P.count]-(related)
            UNWIND relationships(path) AS rel
            WITH DISTINCT rel
            WITH COLLECT(rel) AS relList
            WITH relList, SIZE(relList) AS total
            RETURN
              total,
              [rel IN relList
                #if ($P.skip)
                  [#if ($P.limit) $P.skip..$P.skip + $P.limit #else 0..199 #end]
                #else
                  [#if ($P.limit) 0..$P.limit - 1 #else 0..199 #end]
                #end
                | {
                  identity: elementId(rel),
                  start: elementId(startNode(rel)),
                  end: elementId(endNode(rel)),
                  type: type(rel),
                  properties: properties(rel),
                  elementId: elementId(rel),
                  startNodeElementId: elementId(startNode(rel)),
                  endNodeElementId: elementId(endNode(rel))
                }
              ] AS relationships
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

	<!-- 查询所有标签及其节点数量 -->
	<neo4j id="getAllLabelsWithCount" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="查询所有标签及其节点数量">
		<![CDATA[
        MATCH (n)
        WITH labels(n) AS labels
        UNWIND labels AS label
        RETURN label, COUNT(*) AS count
        ORDER BY count DESC
    ]]>
	</neo4j>
	<!-- 根据label查询节点字段信息（含字段名、数据类型、示例值，不依赖APOC） -->
	<neo4j id="getLabelFieldsSimple" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="根据标签查询节点字段信息（不依赖APOC）">
		<![CDATA[
        MATCH (n:$P.label)
        WITH n
        LIMIT 1
        UNWIND keys(n) AS key
        RETURN key,
               TOSTRING(n[key]) AS sampleValue
        ORDER BY key
    ]]>
	</neo4j>
	<neo4j id="insertAndSelect" resultMap="java.util.HashMap" persistenceUnit="$P.persistenceUnit" description="根据标签查询节点字段信息（不依赖APOC）">
		<![CDATA[
     $P.sql
    ]]>
	</neo4j>
</sqlMap>