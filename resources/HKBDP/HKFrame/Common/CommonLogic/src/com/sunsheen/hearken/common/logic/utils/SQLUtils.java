package com.sunsheen.hearken.common.logic.utils;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.system.base.composite.dao.IDao;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.sysman.ISysUser;
import com.sunsheen.jfids.util.CommonUtil;

public class SQLUtils {
	public static final IDao dao = CommonUtil.getServiceFromScaDomain("DaoComponent",IDao.class);
	@SuppressWarnings("unchecked")
	public static Map<String, Object> getSql(String tableName, String primaryKey, String batchID, Map<String, Object> dataMap, ISysUser currUser) {
		Map<String, Object> retMap = new HashMap<String, Object>();
		primaryKey = tableName+"_id";
		DBSession session = (DBSession) dao.getSession();
		Map<String, Object> paramMap = new HashMap<String, Object>();
		paramMap.put("tableName", tableName);
		StringBuffer fieldBuffer = new StringBuffer();
		StringBuffer valueBuffer = new StringBuffer();
		fieldBuffer.append(primaryKey+",");
		valueBuffer.append("'"+UUID.randomUUID().toString().replaceAll("-", "")+"',");
		fieldBuffer.append("batch_id"+",");
		valueBuffer.append("'"+batchID+"',");
		fieldBuffer.append("opertype"+",");
		valueBuffer.append("'insert',");
		fieldBuffer.append("state"+",");
		valueBuffer.append("'0',");
		fieldBuffer.append("created_user_id"+",");
		valueBuffer.append("'"+currUser.getId()+"',");
		fieldBuffer.append("created_user_name"+",");
		valueBuffer.append("'"+currUser.getUsername()+"',");
//		System.out.println("======"+dataMap);
		List<Map<String, Object>> lists = (List<Map<String, Object>>) session.createDySQLQuery("Field.selectFieldByTable", paramMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
//		System.out.println("字段+"+lists.size());
		for(int i = 0; i < lists.size(); i++) {
			Map<String, Object> map = lists.get(i);
			String key = map.get("field").toString();
			String dataType = map.get("data_type").toString();
//			dataMap.put(key,dataMap.get((i+1)+""));
			fieldBuffer.append(key+",");
			valueBuffer.append(":"+key+",");
			
			//处理主键
			if (key.equalsIgnoreCase(primaryKey)) {
				Object pkValue = dataMap.get(primaryKey);
				if (pkValue == null || "".equals(pkValue)){
					Object pk = null;
					if ("varchar".equalsIgnoreCase(dataType)) {
						pk = UUID.randomUUID().toString().replaceAll("-", "");
					} else if ("int".equalsIgnoreCase(dataType) || "integer".equalsIgnoreCase(dataType) 
							|| "number".equalsIgnoreCase(dataType) || "double".equalsIgnoreCase(dataType) || "float".equalsIgnoreCase(dataType)) {
						pk = (int)(Math.random()*10000000);
					} else {
						System.out.println("无法生成主键...");
					}
					dataMap.put(key, pk);
				}
			}else{
				Object o = dataMap.get(key);
				if (o == null || "".equals(o) || "null".equals(o)) {
					if ("batch_id".equalsIgnoreCase(key)) {
						dataMap.put(key,batchID);
					} else if("created_user_id".equals(key)){
						dataMap.put(key,currUser.getId());
					}else if("created_user_name".equals(key)){
						dataMap.put(key,currUser.getUsername());
					}else if("creation_date".equals(key)){
						dataMap.put(key,new Date());
					}else if("last_updated_user_id".equals(key)){
						dataMap.put(key,currUser.getId());
					}else if("last_updated_user_name".equals(key)){
						dataMap.put(key,currUser.getUsername());
					}else if("last_updated_date".equals(key)){
						dataMap.put(key,new Date());
					}else if("last_updated_ip".equals(key)){
						dataMap.put(key,"");
					}else if("state".equals(key)){
						dataMap.put(key,"0");
					}
				}
			}	
		}
		
		String fieldStr = fieldBuffer.toString();
		String valueStr = valueBuffer.toString();
		fieldStr = fieldStr.substring(0, fieldStr.lastIndexOf(","));
		valueStr = valueStr.substring(0, valueStr.lastIndexOf(","));
		
		String sql = " insert into "+tableName+" ("+fieldStr+") values ("+valueStr+") ";
		String errorSql = " insert into "+tableName+"_error ("+fieldStr+",description) values ("+valueStr+",:description) ";
		retMap.put("rightSql", sql);
		retMap.put("errorSql", errorSql);
		retMap.put("data", dataMap);
		System.out.println("两条SQL语句："+retMap);
		System.out.println("数据："+dataMap);
		return retMap;
	}
	/**
	 * 用于webservice接入时生成相关sql
	 * @param tableName
	 * @param primaryKey
	 * @param batchID
	 * @param dataMap
	 * @param currUser
	 * @return
	 */
	public static Map<String, Object> getSql(String tableName, String batchID, Map<String, Object> dataMap, List<Map<String, String>> fieldList) {
		Map<String, Object> retMap = new HashMap<String, Object>();
		String primaryKey = tableName+"_id";
		StringBuffer fieldBuffer = new StringBuffer();
		StringBuffer valueBuffer = new StringBuffer();
		//添加主键
		fieldBuffer.append(primaryKey+",");
		valueBuffer.append(":"+primaryKey+",");
		dataMap.put(primaryKey, UUID.randomUUID().toString().replaceAll("-", ""));
		//添加其他信息：批次号、创建时间、修改时间等
		fieldBuffer.append("batch_id,");
		valueBuffer.append(":batch_id,");
		dataMap.put("batch_id", batchID);
		fieldBuffer.append("creation_date,");
		valueBuffer.append(":creation_date,");
		dataMap.put("creation_date", new Date());
		fieldBuffer.append("last_updated_date,");
		valueBuffer.append(":last_updated_date,");
		dataMap.put("last_updated_date", new Date());
		for(int i = 0; i < fieldList.size(); i++) {
			Map<String, String> map = fieldList.get(i);
			String key = map.get("fieldcode");
			String dataType = map.get("datatype");
		
			fieldBuffer.append(key+",");
			valueBuffer.append(":"+key+",");
			if ("date".equalsIgnoreCase(dataType)) {  //处理日期类型
				//dataMap.put(key, "date_format('"+dataMap.get(key)+"','%Y-%m-%d %H:%i:%s')");
			} else {
				
			}	
		}
	
		String fieldStr = fieldBuffer.toString();
		String valueStr = valueBuffer.toString();
		fieldStr = fieldStr.substring(0, fieldStr.lastIndexOf(","));
		valueStr = valueStr.substring(0, valueStr.lastIndexOf(","));
		
		String sql = " insert into "+tableName+" ("+fieldStr+") values ("+valueStr+") ";
		String errorSql = " insert into "+tableName+"_error ("+fieldStr+",description) values ("+valueStr+",:description) ";
		retMap.put("rightSql", sql);
		retMap.put("errorSql", errorSql);
		retMap.put("data", dataMap);
		System.out.println("两条SQL语句："+retMap);
		return retMap;
	}
}
