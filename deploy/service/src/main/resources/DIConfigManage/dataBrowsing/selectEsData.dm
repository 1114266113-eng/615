<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectEsData">
    <elasticsearch id="esSelectByDsl" method="post" resultMap="java.util.HashMap"
                   interface="http://192.168.10.7:9200/tcm_classics/_search?pretty" persistenceUnit="$P.persistenceUnit"
                   description="es通过dsl查询">
        <return-scalar column="id" filed="id1"/>
        <![CDATA[
$P.dsl
]]>
    </elasticsearch>
</sqlMap>