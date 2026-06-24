<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectEsData">
    <elasticsearch id="esSelectByDsl" method="post" resultMap="java.util.HashMap"
                   interface="http://192.168.10.7:9200/tcm_classics/_search?pretty" persistenceUnit="es"
                   description="es通过dsl查询">
        <return-scalar column="id" filed="id1"/>
        <![CDATA[
{
  "query": {
    "bool": {
      "must": [
        // 书名筛选
        #if ($P.book_name && $P.book_name != '')
        {
          "term": {
            "book_name": "$P.book_name"
          }
        },
        #end

        // 关键词筛选
        #if ($P.keyword && $P.keyword != '')
        {
          "match": {
            "keywords": "$P.keyword"
          }
        },
        #end

        // 全文搜索
        #if ($P.text && $P.text != '')
        {
          "match": {
            "text": "$P.text"
          }
        },
        #end

        // 综合搜索
        #if ($P.q && $P.q != '')
        {
          "multi_match": {
            "query": "$P.q",
            "fields": ["text", "keywords", "book_name", "chapter"]
          }
        },
        #end

        // 章节筛选
        #if ($P.chapter && $P.chapter != '')
        {
          "match": {
            "chapter": "$P.chapter"
          }
        },
        #end

        // 相关证候
        #if ($P.syndrome && $P.syndrome != '')
        {
          "term": {
            "related_syndromes": "$P.syndrome"
          }
        },
        #end

        // 相关方剂
        #if ($P.prescription && $P.prescription != '')
        {
          "term": {
            "related_prescriptions": "$P.prescription"
          }
        }
        #end
      ]
    }
  },
  "from": #if($P.from) $P.from #else 0 #end,
  "size": #if($P.size) $P.size #else 10 #end,
  "sort": [
    {
      #if($P.sort_field)
      "$P.sort_field": {
        "order": #if($P.sort_order) "$P.sort_order" #else "desc" #end
      }
      #else
      "_score": {
        "order": "desc"
      }
      #end
    }
  ]
}
  ]]>
    </elasticsearch>
</sqlMap>