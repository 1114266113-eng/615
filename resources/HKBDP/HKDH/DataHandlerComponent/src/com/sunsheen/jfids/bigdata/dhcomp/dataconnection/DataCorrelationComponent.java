package com.sunsheen.jfids.bigdata.dhcomp.dataconnection;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedDataEffect;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;
import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

import edu.emory.mathcs.backport.java.util.Collections;

public class DataCorrelationComponent implements Component{

	@Override
	public Result run(Execution execution) {
		// TODO 自动生成的方法存根
		Result result = new Result();
		
		try{
			// 获取当前构件参数列表
			List<Map<String, Object>> params = (List<Map<String, Object>>)execution.getJob().getModel()
					.getConfig().getParams().get(0).get("attribute");
			//获取步骤中的结果集参数
			List<Map<String, Object>> datas = (List<Map<String, Object>>)execution.getResult().getValues()
					.get("data");
			
			//获取上一节点的参数
			List<Map<String, Object>> parentParams = (List<Map<String, Object>>)execution.getResult().getValues()
					.get("in");
			
			//组装sql语句查询出结果
			//List<Map<String, Object>> sqlResult = sessionJRK.createSQLQuery(createSqlText(sessionJRK,parentParams,params)).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			//System.out.println("sqlResultsize="+sqlResult.size());
			//获取每个结果集的数据量并排序
			//List resultSize = sortResultList(datas);
			//List<Map<String, Object>> resultDatas = new ArrayList<Map<String, Object>>();
			
//			Map msg1 = new HashMap();
//			//msg1.put("comrescatalogid", "");
//			msg1.put("datas", afterConnList(datas,params));
//			datas.add(msg1);
			result.setStatus(Boolean.valueOf(true));
			// 存放执行结果传递给下一个节点构件
			Map<Object, Object> retMap = new HashMap();
			retMap.put("retmsg", "已经将执行结果保存！");
			retMap.put("data", getFormattedData(createSqlText(parentParams,params)));
			retMap.put("in", params);
			result.getValues().putAll(retMap);
		}catch(Exception e){
			e.printStackTrace();
			throw new RuntimeException("DataCorrelationComponent(数据关联)步骤异常！",e);
		}finally{
			
		}
		return result;
	}
	
	public FormattedData getFormattedData(String sqlText) throws Exception{
		String driver = Configs.get("DataInConfigs.didriver");
		String url = Configs.get("DataInConfigs.diurl");
		String username = Configs.get("DataInConfigs.diusername");
		String password = Configs.get("DataInConfigs.dipassword");
		// 连续数据库
		Connection connection = null;
		PreparedStatement prep = null;
		ResultSet resultSet = null;
		ResultSetMetaData metaData = null;

		FormattedData data = new FormattedData();
		// Map<String,Object> data = new HashMap<String,Object>();

		FormattedDataEffect fde = new FormattedDataEffect();
		// 转换后数据
		try {
			// 加载驱动程序
			Class.forName(driver);
			connection = DriverManager.getConnection(url, username, password);
			prep = connection.prepareStatement(sqlText);
			// prep.setString(1, batchNumber);
			// 获取结果
			resultSet = prep.executeQuery();
			// 获取各个列的信息
			metaData = resultSet.getMetaData();
			//-------add 18-05-23 修改状态
			while (resultSet.next()) {
				Map<String, FormattedEntity> map = new HashMap<String, FormattedEntity>();
				for (int i = 1; i <= metaData.getColumnCount(); i++) {
					// 列名
					//String col = metaData.getColumnName(i);
					String col = metaData.getColumnLabel(i);
					String x = resultSet.getString(col);
					
					int typeCode = (int) metaData.getColumnType(i);
					//String columnTypeName = metaData.getColumnTypeName(i);
					FormattedEntity fe = new FormattedEntity(null, x);

					if (java.sql.Types.TIMESTAMP == typeCode)
						fe.setType("timestamp");
					if (java.sql.Types.DATE == typeCode)
						fe.setType("date");
					if (java.sql.Types.INTEGER == typeCode||java.sql.Types.BIGINT == typeCode)
						fe.setType("int");
					if (java.sql.Types.FLOAT == typeCode||java.sql.Types.NUMERIC ==typeCode)
						fe.setType("float");
					if (java.sql.Types.DOUBLE == typeCode)
						fe.setType("double");
					if (java.sql.Types.VARCHAR == typeCode||java.sql.Types.CHAR == typeCode)
						fe.setType("varchar");
					
					map.put(col, fe);
					x = null;
					col = null;
				}
				
				
				data.add(map);
				map = null;
			}
			
			
		}catch(Exception e){
			e.printStackTrace();
			throw new Exception(e);
		}finally{
			prep.close();
			resultSet.close();
		}
		
		return data;
	}
	
	public String createSqlText(List<Map<String, Object>> parentParams,List<Map<String, Object>> params){
		DBSession session = DataBaseUtil.getHibernateSession();
		String sql = "select ";
		for (int i = 0; i < parentParams.size(); i++) {
			//sql+= (char)(i+64)+".*,";
			//获取每个表的字段列表
			List fieldsList = session.createDySQLQuery("DHCommonQuery.getFieldsByRes", parentParams.get(i)).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			for(int j=0;j<fieldsList.size();j++){
				//sql+= parentParams.get(i).get("dataclassid").toString().toLowerCase()+"."+((Map)fieldsList.get(j)).get("name_item").toString().toLowerCase()+" as "+(char)(i+97)+"_"+((Map)fieldsList.get(j)).get("name_item").toString().toLowerCase()+",";
				sql+= parentParams.get(i).get("dataclassid").toString().toLowerCase()+"."+((Map)fieldsList.get(j)).get("name_item").toString().toLowerCase()+" as "+parentParams.get(i).get("dataclassid").toString().toLowerCase()+"__"+((Map)fieldsList.get(j)).get("name_item").toString().toLowerCase()+",";
				
			}
			fieldsList=null;
			
		}
		sql = sql.substring(0, sql.length()-1);
		sql += " from ";
		for (int i = 0; i < parentParams.size(); i++) {
			sql+= parentParams.get(i).get("dataclassid").toString().toLowerCase()+",";
		}
		sql = sql.substring(0, sql.length()-1);
		sql+= " where 1=1 ";
		for (int i = 0; i < params.size(); i++) {
			sql+= " and "+params.get(i).get("tablename1").toString().toLowerCase()+"."+params.get(i).get("name_item1").toString().toLowerCase()+"="+
					params.get(i).get("tablename2").toString().toLowerCase()+"."+params.get(i).get("name_item2").toString().toLowerCase();
		}
		System.out.println("sql="+sql);
		return sql;
	}
	
	public FormattedData setFormattedData(List<Map<String, Object>> sqlResult){
		FormattedData formattedData = new FormattedData();
		for (Map<String, Object> map : sqlResult) {
			Map<String, FormattedEntity> map1 = new HashMap<String, FormattedEntity>();
			
			for (Map.Entry<String, Object> entry : map.entrySet()) {  
				String key = entry.getKey().toString(); 
				String type = entry.getValue().getClass().getName();
				
				String value = entry.getValue().toString();  
				//System.out.println("key=" + key + " value=" + value +" type="+type);  
				
				FormattedEntity fe = new FormattedEntity(null, value);
				if ("java.sql.Timestamp".equals(type)||"java.sql.Time".equals(type))
					fe.setType("timestamp");
				if ("java.sql.Date".equals(type))
					fe.setType("date");
				if ("java.lang.Integer".equals(type)||"java.sql.BIGINT".equals(type))
					fe.setType("int");
				if ("java.lang.FLOAT".equals(type)||"java.sql.NUMERIC".equals(type))
					fe.setType("float");
				if ("java.sql.DOUBLE".equals(type))
					fe.setType("double");
				if ("java.lang.String".equals(type))
					fe.setType("varchar");
				map1.put(key, fe);
		    } 
			formattedData.add(map1);
			map1 = null;
		}
		
		
		return formattedData;
	}
	
	
	public List sortResultList(List<Map<String, Object>> datas){
		
		List resultSize = new ArrayList();
		for (Map object : datas) {
			Map resultSizeMap = new HashMap();
			resultSizeMap.put("size", ((FormattedData)(object.get("datas"))).size());
			resultSizeMap.put("comrescatalogid", object.get("comrescatalogid"));
			resultSize.add(resultSizeMap);
		}
		
		if(resultSize != null && resultSize.size() > 0) {
			Collections.sort(resultSize, new Comparator<Map>() {

				@Override
				public int compare(Map m1, Map m2) {
					int ret = 0;
					if(((int)m1.get("size")) < ((int)m2.get("size"))){
						ret = -1;
					}else{
						ret = 1;
					}
					return ret;
				}
			});
		}
		
		return resultSize;
	}

	
	public FormattedData afterConnList(List resultList,List paramsData){
		FormattedData formattedData = new FormattedData();
		Map resultAfterMap = new HashMap();
		//组装一个装有每个结果集对应下标的map
		Map resultIndexMap = new HashMap();
		for (int i = 0; i < resultList.size(); i++) {
			resultIndexMap.put(((Map)resultList.get(i)).get("comrescatalogid"),i);
			//resultIndexMap.put("index",i);
		}
		
		
//		List resultSizeList = sortResultList(resultList);
//		List resultSizeListTemp = resultSizeList.
//		boolean whileFlag = true;
//		while(whileFlag){
//			
//		}

		
		
		//直接按照连接条件组装结果集
		Map<String, FormattedEntity> FormattedMap = new HashMap<String, FormattedEntity>();
		for(int i=0;i<paramsData.size();i++){
			//首先判断是否已经生成了一个结果集
			if(formattedData.size()>0){//已经生成一个结果集
				
				
			}
			String comrescatalogid01 = ((Map)(paramsData.get(i))).get("rescataid1").toString();
			String field01 = ((Map)(paramsData.get(i))).get("name_item1").toString().toLowerCase();
			String comrescatalogid02 = ((Map)(paramsData.get(i))).get("rescataid2").toString();
			String field02 = ((Map)(paramsData.get(i))).get("name_item2").toString().toLowerCase();
			
			//若formattedData暂时没有值，则先做两条件的连接
			FormattedData data01 = (FormattedData)((Map)resultList.get((int)resultIndexMap.get(comrescatalogid01))).get("datas");
			
			FormattedData data02 = (FormattedData)((Map)resultList.get((int)resultIndexMap.get(comrescatalogid02))).get("datas");
			
			//组装结果集
			
//			for (Map<String, FormattedEntity> map2 : data01) {
//				for (String key : map2.keySet()) { 
//						FormattedMap.put(key, null);
//					} 
//			}
//			for (Map<String, FormattedEntity> map2 : data02) {
//				for (String key : map2.keySet()) { 
//						FormattedMap.put(key, null);
//					} 
//			}
			//向结果集中添加满足条件的数据
			for(int j=0;j<data01.size();j++){
				for (int j2 = 0; j2 < data02.size(); j2++) {
					if(data01.get(j).get(comrescatalogid01+"|"+field01).toString().equals(data02.get(j2).get(comrescatalogid02+"|"+field02).toString())){
						Map<String,FormattedEntity> oneLineMap01 = data01.get(j);
						
						for (String key : oneLineMap01.keySet()) {
							String tkey = key; 
							String type = oneLineMap01.get(key).getType();
							
							String value = oneLineMap01.get(key).getValue();
							
							FormattedEntity fe = new FormattedEntity(null, value);
							fe.setType(type);
							FormattedMap.put(tkey, fe);
						} 
						Map<String,FormattedEntity> oneLineMap02 = data02.get(j2);
						for (String key : oneLineMap02.keySet()) {
							String tkey = key; 
							String type = oneLineMap02.get(key).getType();
							
							String value = oneLineMap02.get(key).getValue();
							
							FormattedEntity fe = new FormattedEntity(null, value);
							fe.setType(type);
							FormattedMap.put(tkey, fe);
						}
						formattedData.add(FormattedMap);
					}
					
				}
			}
			
		}
		System.out.println("size:"+formattedData.size());
		return formattedData;
	}
	
	//对等值条件做一定的排序
	
	//------------------------------------------------------------------------------------------------------------------
	
	/**
	 * 获取结果集连接信息
	 * @param resultList
	 * @param paramsData
	 * @return
	 */
	public FormattedData getConnResult(List resultList,List paramsData){
		//1、首先生成结果集与数据量的对应关系的map
		Map resultSizeMap = getResultSizeMap(resultList);
		//2.调整where条件的顺序
		
		
		return null;
	}
	
	public Map getResultSizeMap(List resultList){
		Map resultSizeMap = new HashMap();
		
		for (int i = 0; i < resultList.size(); i++) {
			Map<String,Object> resultListTempMap = (Map<String,Object>)resultList.get(i);
			resultSizeMap.put(resultListTempMap.get("tablename"), ((List)(resultListTempMap.get("data"))).size());
		}
		return resultSizeMap;
	}
	
	public List getResultParamsList(List paramsData){
		List resultParamsList = new ArrayList();
		//循环两次，先调整里面的顺序，再调整外面的
		
		
		return resultParamsList;
	}
}
