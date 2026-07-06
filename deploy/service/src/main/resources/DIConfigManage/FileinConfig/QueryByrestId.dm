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