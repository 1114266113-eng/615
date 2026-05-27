package com.sunsheen.hkbdp.hkdshare.servicetest.webservice;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.sf.json.JSONArray;
import net.sf.json.JSONObject;

import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class ResolutionGridData {
			
	public String resData(String sql){
		List<Map> keyList=new ArrayList<Map>();
		Map gridMap=new HashMap(),metaData = new HashMap();
		DBSession ss=DataBaseUtil.getHibernateSession("JRK");
		try{
			List<Map<String,Object>> list=ss.createSQLQuery(sql).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			List<Map<String,Object>> listResult=new ArrayList<Map<String,Object>>();
			String json="";
			if(list.size()>0){
				for(String key:list.get(0).keySet()){
					Map name=new HashMap();
					name.put("name", key.toUpperCase());
					keyList.add(name);
				}
				for(int i = 0 ; i < list.size() ; i++){
					Map MapResult=list.get(i);
					Map<String,Object> maps=new HashMap<String,Object>();
					for (Object key : MapResult.keySet()) {
						maps.put(key.toString().toUpperCase(), MapResult.get(key)!=null?MapResult.get(key).toString():"");
					}
					listResult.add(maps);
				}
			}
			metaData.put("fields", keyList);
			metaData.put("totalProperty","count");
			metaData.put("root","data");
			//键
			gridMap.put("metaData", metaData);
			//值
			gridMap.put("data", JSONArray.fromObject(listResult));
			//总数
			gridMap.put("count", listResult.size());
		}catch(Exception e){
				throw e;
		}
		return JSONObject.fromObject(gridMap).toString();
	}
}
