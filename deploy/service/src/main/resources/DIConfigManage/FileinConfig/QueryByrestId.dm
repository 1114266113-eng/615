<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="QueryByrestId">
    <neo4j id="getDataByLabel" description="" persistenceUnit='$P.system_persistenceUnit'>
        <![CDATA[
            MATCH (s:$P.label)
            #if($P.name && $P.name != '')
                WHERE s.name CONTAINS '$P.name'
            #end
            RETURN s.name AS name
            ORDER BY s.name; 
        ]]>
    </neo4j>

    <neo4j id="getDataAndRelationByLabel" description="获取标签下的n个节点及关系" persistenceUnit='$P.system_persistenceUnit'>
        <![CDATA[
            MATCH (n:$P.label)
            #if($P.name && $P.name != '')
                WHERE n.name = '$P.name'
            #end
            WITH n
            LIMIT $P.limit
            OPTIONAL MATCH (n)-[r]-()
            WITH
            collect(DISTINCT n) AS ns,
            collect(DISTINCT r) AS rs
            RETURN
            [n IN ns | {
                name: n.name,
                elementId: elementId(n)
            }] AS nodes,
            [r IN rs WHERE r IS NOT NULL | {
                id: elementId(r),
                source: elementId(startNode(r)),
                target: elementId(endNode(r)),
                type: type(r)
            }] AS links
        ]]>
    </neo4j>

    <neo4j id="getDataAndRelationByLabelAndCount" description="获取标签下的某个节点及n级关系" persistenceUnit='$P.system_persistenceUnit'>
        <![CDATA[ 
            MATCH (start:$P.label {name: '$P.name'})
			MATCH path = (start)-[*1..$P.count]-(connected)
			WITH 
				collect(DISTINCT connected) AS allNodesRaw,
				collect(DISTINCT relationships(path)) AS allRelLists
			UNWIND allRelLists AS relList
			UNWIND relList AS rel
			WITH 
				collect(DISTINCT allNodesRaw) AS nodeLists,
				collect(DISTINCT rel) AS allRels
			UNWIND nodeLists AS nodes
			WITH 
				reduce(acc = [], n IN nodes | acc + n) AS allNodes,
				allRels
			RETURN 
				[node IN allNodes | {
					labels: labels(node),
					name: node.name,
					elementId: elementId(node)
				}] AS nodes,
				[rel IN allRels | {
					identity: elementId(rel),
					start: elementId(startNode(rel)),
					end: elementId(endNode(rel)),
					elementId: elementId(rel)
				}] AS links
        ]]>
    </neo4j>
	
    <neo4j id="getDataBySymptom" description="" persistenceUnit='$P.system_persistenceUnit'>
        <![CDATA[
            MATCH (instance:疾病证型实例)
            WHERE ALL(symptom IN $P.symptom_list 
                    WHERE EXISTS((instance)-[:包含症状]->(:症状 {name: symptom})))
            RETURN instance.name AS instance_name
        ]]>
    </neo4j>

    <neo4j id="getAllLabel" description="" persistenceUnit='$P.system_persistenceUnit'>
        <![CDATA[
            CALL db.labels()
            
        ]]>
    </neo4j>
	
</sqlMap>