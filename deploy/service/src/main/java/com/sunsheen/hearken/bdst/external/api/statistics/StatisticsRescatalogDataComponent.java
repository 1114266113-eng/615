package com.sunsheen.hearken.bdst.external.api.statistics;


import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 资料集数据统计组件
 */
@Service("StatisticsRescatalogDataComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class StatisticsRescatalogDataComponent extends ABaseComponent {
    private static final Logger log = LoggerFactory.getLogger(StatisticsRescatalogDataComponent.class);
    
    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote
    @Component(name = "StatisticsRescatalogDataComponent", memo = "资料集数据统计组件", type = "data")
    @Params({})
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集数据")
    })
    public Object run(Map param) {
        
        //获取结构化资料集数据统计
        Map structuredMap = getStructuredMap();
        //获取非结构化资料集数据统计
        Map unstructuredMap = getUnstructuredMap();
        //获取多媒体数据统计
        Map multimediaMap = getMultimediaMap();

        Map sumData = new HashMap<>();
        sumData.put("structuredDataCount", structuredMap.get("structuredDataCount"));
        sumData.put("unstructuredDataCount", unstructuredMap.get("unstructuredDataCount"));
        sumData.put("multimediaDataCount", multimediaMap.get("multimediaDataCount"));

        Map ret = new HashMap<>();
        ret.put("sumData", sumData);
        ret.put("structuredDataList", structuredMap.get("structuredDataList"));
        ret.put("unstructuredDataList", unstructuredMap.get("unstructuredDataList"));
        ret.put("multimediaDataList", multimediaMap.get("multimediaDataList"));
        return ret;
    }

    private Map getMultimediaMap() {
        // TODO Auto-generated method stub
        Map pa = new HashMap<>();
        pa.put("dataId", "StatisticsRescatalog.selectmu");
        float multimediaDataCount = 0;
        List<Map<String, Object>> list = (List<Map<String, Object>>)queryDataForList.run(pa);
        for(Map<String, Object> map : list){
            float dataCount = Float.parseFloat(map.get("datacount").toString());
            multimediaDataCount += dataCount;
        }
        Map multimediaMap = new HashMap<>();
        multimediaMap.put("multimediaDataCount", multimediaDataCount);
        multimediaMap.put("multimediaDataList", list);
        return multimediaMap;

    }

    private Map getUnstructuredMap() {
        // TODO Auto-generated method stub
        Map pa = new HashMap<>();
        pa.put("dataId", "StatisticsRescatalog.selectun");
        float unstructuredDataCount = 0;
        List<Map<String, Object>> list = (List<Map<String, Object>>)queryDataForList.run(pa);
        for(Map<String, Object> map : list){
            float dataCount = Float.parseFloat(map.get("datacount").toString());
            unstructuredDataCount += dataCount;
        }
        
        Map unstructuredMap = new HashMap<>();
        unstructuredMap.put("unstructuredDataCount", unstructuredDataCount);
        unstructuredMap.put("unstructuredDataList", list);
        return unstructuredMap;
    }

    private Map getStructuredMap(){

        Map pa = new HashMap<>();
        pa.put("dataId", "StatisticsRescatalog.select_sum");
        List<Map<String, Object>> list = (List<Map<String, Object>>)queryDataForList.run(pa);
        long structuredDataCount = 0;
        for(Map<String, Object> map : list){
            long dataCount =  Long.parseLong(map.get("dataCount")==null?"0":map.get("dataCount").toString());
            structuredDataCount += dataCount;
            map.put("dataCount", dataCount);
        }
        Map structuredMap = new HashMap<>();
        structuredMap.put("structuredDataCount", structuredDataCount);
        structuredMap.put("structuredDataList", list);
        return structuredMap;
    }

    // private Map getStructuredMap() {
    //     // TODO Auto-generated method stub
    //     Map pa = new HashMap<>();
    //     pa.put("dataId", "StatisticsRescatalog.select");
    //     List<Map<String, Object>> list = (List<Map<String, Object>>)queryDataForList.run(pa);

    //     List<Map<String, Object>> structuredDataList = new ArrayList<>();
    //     float structuredDataCount = 0;
    //     for(Map<String, Object> map : list){
    //         Map rescatalogData = new HashMap<>();
    //         rescatalogData.put("rescatalog_id", map.get("rescatalog_id"));
    //         rescatalogData.put("rescatalog_name", map.get("rescatalog_name"));
    //         String storage_type = (String) map.get("storage_type");
    //         if(storage_type.equals("neo4j")){
    //             float dataCount = getNeo4jDataCount(map);
    //             structuredDataCount += dataCount;
    //             rescatalogData.put("dataCount", dataCount);
    //             structuredDataList.add(rescatalogData);
    //         }else if(storage_type.equals("elasticsearch")){
    //             float dataCount = getElasticsearchDataCount(map);
    //             structuredDataCount += dataCount;
    //             rescatalogData.put("dataCount", dataCount);
    //             structuredDataList.add(rescatalogData);
    //         }
    //     }
    //     //数据库资料集数据统计
    //     List<Map<String, Object>> databaseDataCountList = getDatabaseDataCount(list);
    //     for(Map<String, Object> map : databaseDataCountList){
    //         structuredDataCount += Float.parseFloat(map.get("dataCount").toString());
    //         structuredDataList.add(map);
    //     }
    //     Map structuredMap = new HashMap<>();
    //     structuredMap.put("structuredDataCount", structuredDataCount);
    //     structuredMap.put("structuredDataList", structuredDataList);
    //     return structuredMap;
    // }

    // private float getDatabaseDataCount(Map<String, Object> map) {
    //     // TODO Auto-generated method stub
    //     Map<String, Object> paMap = new HashMap<>();
    //     paMap.put("dataId", "StatisticsRescatalog.getDataBaseCount");
    //     paMap.put("table_code", map.get("table_code"));
    //     List<Map<String, Object>> neolist = (List<Map<String, Object>>)queryDataForList.run(paMap);
    //     return Float.parseFloat(neolist.get(0).get("datacount").toString());
    // }

    // private float getNeo4jDataCount(Map<String, Object> map){
    //     String connect_id = (String) map.get("connect_id");
    //     if(!ServiceContexts.getDataSourceAdapter(DataSourceType.NEO4J).containDataSource(connect_id)){
    //         ServiceContexts.getDataSourceAdapter(DataSourceType.NEO4J).addDataSource(connect_id, map);
    //     }
    //     Map neomap = new HashMap<>();
    //     neomap.put("dataId", "StatisticsRescatalog.getNeo4jDataCount");
    //     neomap.put("system_persistenceUnit", connect_id);
    //     List<Map<String, Object>> neolist = (List<Map<String, Object>>)queryDataForList.run(neomap);
    //     return Float.parseFloat(neolist.get(0).get("nodeCount").toString());
    // }

    // private float getElasticsearchDataCount(Map<String, Object> map){
    //     String connect_id = (String) map.get("connect_id");
    //     if(!ServiceContexts.getDataSourceAdapter(DataSourceType.ELASTICSEARCH).containDataSource(connect_id)){
    //         ServiceContexts.getDataSourceAdapter(DataSourceType.ELASTICSEARCH).addDataSource(connect_id, map);
    //     }
    //     Map neomap = new HashMap<>();
    //     neomap.put("system_table_code", map.get("table_code"));
    //     neomap.put("dataId", "StatisticsRescatalog.getElasticsearchDataCount");
    //     neomap.put("system_persistenceUnit", connect_id);
    //     try{
    //         List<Map<String, Object>> neolist = (List<Map<String, Object>>)queryDataForList.run(neomap);
    //         return Float.parseFloat(neolist.get(0).get("count").toString());
    //     }catch(Exception e){
    //         log.error("connect_id为{}时，获取elasticsearch数据统计失败，错误信息为：{}", connect_id, e.getMessage());
    //     }
    //     return 0;
    // }

    // private List<Map<String, Object>> getDatabaseDataCount(List<Map<String, Object>> list){

    //     Map<String, String> datasqlMap = new HashMap<>();
    //     for(Map<String, Object> map : list){
    //         String storage_type = (String) map.get("storage_type");
    //         if(!storage_type.equals("database")){
    //             continue;
    //         }
    //         String rescatalog_id = (String) map.get("rescatalog_id");
    //         String datasql = String.format("select '%s' as rescatalog_id, count(*) as datacount from %s", rescatalog_id, map.get("table_code"));
    //         String databaseUniqueKey = map.get("url").toString() + map.get("username") + map.get("password");
            
    //         if(datasqlMap.containsKey(databaseUniqueKey)){
    //             datasql = (String) datasqlMap.get(databaseUniqueKey) + " union all " + datasql;
    //             datasqlMap.put(databaseUniqueKey, datasql);
    //         }else{
    //             datasqlMap.put(databaseUniqueKey, datasql);
    //         }
    //     }
    //     Map<String, Float> rescatalogCount = new HashMap<>();
    //     Map<String, Object> paMap = new HashMap<>();
    //     paMap.put("dataId", "StatisticsRescatalog.getDataBaseCount1");
    //     for(String databaseUniqueKey : datasqlMap.keySet()){
    //         String datasql = (String) datasqlMap.get(databaseUniqueKey);
    //         paMap.put("$SQL", datasql);
    //         List<Map<String, Object>> neolist = (List<Map<String, Object>>)queryDataForList.run(paMap);
    //         for(Map<String, Object> neo : neolist){
    //             String rescatalog_id = (String) neo.get("rescatalog_id");
    //             rescatalogCount.put(rescatalog_id, Float.parseFloat(neo.get("datacount").toString()));
    //         }
    //     }

    //     List<Map<String, Object>> databaseDataCountList = new ArrayList<>();
    //     for(Map<String, Object> map : list){
    //         String rescatalog_id = (String) map.get("rescatalog_id");
    //         if(!rescatalogCount.containsKey(rescatalog_id)){
    //             continue;
    //         }
    //         Float dataCount = rescatalogCount.get(rescatalog_id);
    //         Map rescatalogData = new HashMap<>();
    //         rescatalogData.put("rescatalog_id", map.get("rescatalog_id"));
    //         rescatalogData.put("rescatalog_name", map.get("rescatalog_name"));
    //         rescatalogData.put("dataCount", dataCount);
    //         databaseDataCountList.add(rescatalogData);
    //     }
    //     return databaseDataCountList;
    // }
}
