<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="ClassicalTCMSearch">
    
    <elasticsearch id="getHealth" method="get" interface="$P.system_db_url/_cluster/health" resultMap="java.util.HashMap" description="集群状态" persistenceUnit='$P.system_persistenceUnit'>
		<![CDATA[
			
		]]>
	</elasticsearch>
	
	<elasticsearch id="classicsCount" method="get" interface="$P.system_db_url/$P.system_table_code/_count" resultMap="java.util.HashMap" description="索引文档总数" persistenceUnit='$P.system_persistenceUnit'>
		
	</elasticsearch>
	
	<elasticsearch id="classicsMapping" method="get" interface="$P.system_db_url/$P.system_table_code/_mapping" resultMap="java.util.HashMap" description="字段类型定义" persistenceUnit='$P.system_persistenceUnit'>
		
	</elasticsearch>
	
	<elasticsearch id="searchClassics" method="get" interface="$P.system_db_url/$P.system_table_code/_search" resultMap="java.util.HashMap" description="核心古籍检索" persistenceUnit='$P.system_persistenceUnit'>
		
	</elasticsearch>
	
	<elasticsearch id="getDocById" method="get" interface="$P.system_db_url/$P.system_table_code/_doc/$P.doc_id" resultMap="java.util.HashMap" description="按 ID 取单条" persistenceUnit='$P.system_persistenceUnit'>
		
	</elasticsearch>
</sqlMap>