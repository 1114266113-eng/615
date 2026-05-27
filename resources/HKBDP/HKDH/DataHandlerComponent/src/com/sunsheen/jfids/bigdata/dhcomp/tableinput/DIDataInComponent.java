package com.sunsheen.jfids.bigdata.dhcomp.tableinput;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.transform.Transformers;

import com.alibaba.fastjson.JSON;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;
import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class DIDataInComponent implements Component{

	@Override
	public Result run(Execution execution) {
		// TODO 自动生成的方法存根
		Result result = new Result();
		
		DBSession sessionJRK = DataBaseUtil.getHibernateSession("JRK");
		try{
			// 获取当前构件参数列表
			List<Map<String, Object>> params = (List<Map<String, Object>>)execution.getJob().getModel()
					.getConfig().getParams().get(0).get("attribute");
			
			List<Map<String, Object>> datas = new ArrayList<Map<String, Object>>();
			
			
			//若选择了多条资源目录，则本类不做数据库操作
			if(params.size()>1){
				result.setStatus(Boolean.valueOf(true));
				// 存放执行结果传递给下一个节点构件
				Map<Object, Object> retMap = new HashMap();
				retMap.put("retmsg", "已经将执行结果保存！");
				retMap.put("data", datas);
				retMap.put("in", params);
				result.getValues().putAll(retMap);
				return result;
			}
			//若值选择了一条，则做下面的操作
			
			//获取sql语句
			List<Map<String, Object>> sqlText = getSqlList(params);
			//循环查询，并将结果保存
			for(int i=0;i<params.size();i++){
				Map msg1 = new HashMap();
				List<Map<String, Object>> sqlResult = sessionJRK.createSQLQuery(sqlText.get(i).get("sqltext").toString()).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
				msg1.put("comrescatalogid", sqlText.get(i).get("comrescatalogid").toString());
				msg1.put("datas", setFormattedData(sqlResult,sqlText.get(i).get("comrescatalogid").toString()));
				System.out.println("source:"+msg1);
				datas.add(msg1);
			}
			result.setStatus(Boolean.valueOf(true));
			// 存放执行结果传递给下一个节点构件
			Map<Object, Object> retMap = new HashMap();
			retMap.put("retmsg", "已经将执行结果保存！");
			retMap.put("data", datas);
			retMap.put("in", params);
			result.getValues().putAll(retMap);
		}catch(Exception e){
			e.printStackTrace();
			throw new RuntimeException("DIDataInComponent(设置抽取数据)步骤异常！",e);
		}finally{
			
		}
		return result;
	}

	public List getSqlList(List<Map<String, Object>> params){
		List sqlList = new ArrayList();
		
		for (Map<String, Object> map : params) {
			Map msg = new HashMap();
			msg.put("comrescatalogid", map.get("comrescatalogid"));
			msg.put("sqltext", "select * from "+map.get("dataclassid")+" where sysisnew='Y'");
			sqlList.add(msg);
		}
		
		return sqlList;
	}
	
	public FormattedData setFormattedData(List<Map<String, Object>> sqlResult,String comrescatalogid){
		FormattedData formattedData = new FormattedData();
		for (Map<String, Object> map : sqlResult) {
			Map<String, FormattedEntity> map1 = new HashMap<String, FormattedEntity>();
			
			for (Map.Entry<String, Object> entry : map.entrySet()) {  
				String key = comrescatalogid+"|"+entry.getKey().toString(); 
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
}
