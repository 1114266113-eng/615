<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="TCMDiagnosis">
    <!-- 加载标准症状列表 -->
    <neo4j id="loadStandardSymptoms" description="加载标准症状列表" persistenceUnit='$P.system_persistenceUnit'>
        <![CDATA[
            MATCH (s:症状)
            RETURN s.name AS name
            ORDER BY s.name
        ]]>
    </neo4j>

    <!-- 查找同时包含所有症状的单个证型实例 -->
    <neo4j id="findInstancesContainingAllSymptoms" description="查找包含所有症状的证型" persistenceUnit='$P.system_persistenceUnit'>
        <![CDATA[
            MATCH (instance:疾病证型实例)
            WHERE ALL(symptom IN $P.symptom_list
                    WHERE EXISTS((instance)-[:包含症状]->(:症状 {name: symptom})))
            RETURN instance.name AS instance_name
        ]]>
    </neo4j>

    <!-- 查询症状对应的证型实例（包括症状本身和逻辑关系关联的） -->
    <neo4j id="getInstancesBySymptomWithLogic" description="查询症状对应的证型（含逻辑关系）" persistenceUnit='$P.system_persistenceUnit'>
        <![CDATA[
            MATCH (s:症状 {name: '$P.symptom_name'})-[:包含症状]-(instance:疾病证型实例)
            RETURN instance.name AS instance_name
            UNION
            MATCH (s:症状 {name: '$P.symptom_name'})-[:逻辑关系]->(related:症状)
            MATCH (related)-[:包含症状]-(instance:疾病证型实例)
            RETURN instance.name AS instance_name
        ]]>
    </neo4j>

    <!-- 获取证型实例的基本信息（不含治法方剂） -->
    <neo4j id="getInstanceBasicInfo" description="获取证型实例基本信息" persistenceUnit='$P.system_persistenceUnit'>
        <![CDATA[
            MATCH (instance:疾病证型实例 {name: '$P.instance_name'})
            OPTIONAL MATCH (instance)-[:包含症状]->(s:症状)
            OPTIONAL MATCH (instance)-[:审证求因]->(pathogenesis:病机实例)
            OPTIONAL MATCH (analysis)-[:求因明机]->(pathogenesis)
            RETURN instance.name AS 证型实例,
                   COLLECT(DISTINCT s.name) AS 症状列表,
                   pathogenesis.name AS 病机,
                   labels(analysis)[0] AS 分析类型,
                   analysis.name AS 分析名称
        ]]>
    </neo4j>

    <!-- 获取证型实例的完整信息（含治法方剂药物） -->
    <neo4j id="getInstanceFullDetail" description="获取证型实例完整信息" persistenceUnit='$P.system_persistenceUnit'>
        <![CDATA[
            MATCH (instance:疾病证型实例 {name: '$P.instance_name'})
            OPTIONAL MATCH (instance)-[:审证求因]->(pathogenesis:病机实例)
            OPTIONAL MATCH (pathogenesis)-[:明机立法]->(therapy:治法)
            OPTIONAL MATCH (therapy)-[:立法组方]->(prescription:方剂)
            OPTIONAL MATCH (prescription)-[:组方用药]->(medicine:药物)
            RETURN DISTINCT
                   therapy.name AS 治法,
                   prescription.name AS 方剂,
                   medicine.name AS 药物
        ]]>
    </neo4j>

    <!-- 为单个证型构建树形结构（完全匹配时使用） -->
    <neo4j id="buildTreeForInstance" description="为单个证型构建树形结构" persistenceUnit='$P.system_persistenceUnit'>
        <![CDATA[
            MATCH (instance:疾病证型实例 {name: '$P.instance_name'})
            OPTIONAL MATCH (instance)-[:包含症状]->(s:症状)
            OPTIONAL MATCH (instance)-[:审证求因]->(pathogenesis:病机实例)
            OPTIONAL MATCH (analysis)-[:求因明机]->(pathogenesis)
            OPTIONAL MATCH (pathogenesis)-[:明机立法]->(therapy:治法)
            OPTIONAL MATCH (therapy)-[:立法组方]->(prescription:方剂)
            OPTIONAL MATCH (prescription)-[:组方用药]->(medicine:药物)
            RETURN DISTINCT
                   instance.name AS 证型实例,
                   COLLECT(DISTINCT s.name) AS 症状列表,
                   pathogenesis.name AS 病机,
                   labels(analysis)[0] AS 分析类型,
                   analysis.name AS 分析名称,
                   therapy.name AS 治法,
                   prescription.name AS 方剂,
                   medicine.name AS 药物
        ]]>
    </neo4j>
</sqlMap>
