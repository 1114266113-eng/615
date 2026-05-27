package com.sunsheen.jfids.bigdata.hkdi.ssdi.second;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class InitDataConver {
	
	public static List<Map<String,Object>> execute(List<Map<String, Object>> dataList,
			String configid){
		String sql1 = "	select * from mongo_map_temp where configid='"+configid+"'";
		DBSession session = DataBaseUtil.getHibernateSession();
		List<Map<String,String>> metaList = session.createSQLQuery(sql1).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		Map<String,String> mapping = convertToMap(metaList);
		List<Map<String,Object>> storeList = finalData(dataList,mapping);
		return storeList;
	}

	private static List<Map<String,Object>> finalData(List<Map<String,Object>> dataList,Map<String,String> dataMap){
		List<Map<String,Object>> retList = new ArrayList<>();
		Map<String,Object> retMap =null;
		for(Map<String,Object> map : dataList){
			retMap = new HashMap<>();
			for(Map.Entry<String, String> entry : dataMap.entrySet()) {
				String target_field = entry.getKey();
				String source_field = entry.getValue();
				map = upperKey(map);
				if(map.containsKey(source_field)){
					retMap.put(target_field, map.get(source_field));
				}
			}
			retList.add(retMap);
		}
		return retList;
	}
	
	private static Map<String,Object> upperKey(Map<String, Object> map){
		Map<String,Object> retMap = new HashMap<>();
		for(Map.Entry<String, Object> entry : map.entrySet()) {
			retMap.put(entry.getKey().toUpperCase(), entry.getValue());
		}
		return retMap;
	}
	/**
	 * 源数据字段和目标数据字段的映射
	 * @param list
	 * @return
	 */
	private static Map<String,String> convertToMap(List<Map<String,String>> list){
		Map<String,String> retMap = new HashMap<>();
		for(Map<String,String> map : list){
			retMap.put(map.get("target_field").toUpperCase(),map.get("source_field").toUpperCase());
		}
		return retMap;
	}
	
}
