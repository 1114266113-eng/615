<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="selectEsData">
    <elasticsearch id="esSelectByDsl" method="post" resultMap="java.util.HashMap"
                   interface="http://192.168.10.7:9200/tcm_classics/_search?pretty" persistenceUnit="$P.persistenceUnit"
                   description="es通过dsl查询">
        <return-scalar column="id" filed="id1"/>
        <![CDATA[
{
  "query": {
    "bool": {
      #set($hasCondition = false)
      #if ($P.book_name && $P.book_name != '')
        #set($hasCondition = true)
      #end
      #if ($P.chapter && $P.chapter != '')
        #set($hasCondition = true)
      #end
      #if ($P.text && $P.text != '')
        #set($hasCondition = true)
      #end
      #if ($P.keywords && $P.keywords != '')
        #set($hasCondition = true)
      #end
      #if ($P.page && $P.page != '' && $P.page != '0')
        #set($hasCondition = true)
      #end
      #if ($P.created_at_start && $P.created_at_start != '')
        #set($hasCondition = true)
      #end
      #if ($P.created_at_end && $P.created_at_end != '')
        #set($hasCondition = true)
      #end
      #if ($P.q && $P.q != '')
        #set($hasCondition = true)
      #end

      #if ($hasCondition)
      "must": [
        #if ($P.book_name && $P.book_name != '')
        {
          "match": {
            "book_name": "$P.book_name"
          }
        },
        #end
        #if ($P.chapter && $P.chapter != '')
        {
          "match": {
            "chapter": "$P.chapter"
          }
        },
        #end
        #if ($P.text && $P.text != '')
        {
          "match": {
            "text": "$P.text"
          }
        },
        #end
        #if ($P.keywords && $P.keywords != '')
        {
          "match": {
            "keywords": "$P.keywords"
          }
        },
        #end
        #if ($P.page && $P.page != '' && $P.page != '0')
        {
          "term": {
            "page": $P.page
          }
        },
        #end
        #if ($P.created_at_start && $P.created_at_start != '' && $P.created_at_end && $P.created_at_end != '')
        {
          "range": {
            "created_at": {
              "gte": "$P.created_at_start",
              "lte": "$P.created_at_end"
            }
          }
        },
        #end
        #if ($P.created_at_start && $P.created_at_start != '' && !$P.created_at_end)
        {
          "range": {
            "created_at": {
              "gte": "$P.created_at_start"
            }
          }
        },
        #end
        #if ($P.created_at_end && $P.created_at_end != '' && !$P.created_at_start)
        {
          "range": {
            "created_at": {
              "lte": "$P.created_at_end"
            }
          }
        },
        #end
        #if ($P.q && $P.q != '')
        {
          "multi_match": {
            "query": "$P.q",
            "fields": ["book_name", "chapter", "text", "keywords"]
          }
        }
        #end
      ]
      #else
      "must": [
        {
          "match_all": {}
        }
      ]
      #end
    }
  },
  "from": #if($P.from) $P.from #else 0 #end,
  "size": #if($P.size) $P.size #else 10 #end,
  "sort": [
    {
      #if($P.sort_field && $P.sort_field != '')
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