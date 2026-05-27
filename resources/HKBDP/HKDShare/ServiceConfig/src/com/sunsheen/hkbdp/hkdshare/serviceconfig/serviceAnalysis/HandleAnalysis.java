package com.sunsheen.hkbdp.hkdshare.serviceconfig.serviceAnalysis;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.hibernate.Query;
import org.hibernate.transform.Transformers;

import com.sunsheen.hkbdp.hkdshare.serviceconfig.service.PutNullObj;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class HandleAnalysis {
	public String anylisis(Map<String, Object>data,List<Map<String,Object>> listType) throws Exception{
		String ret="";//结果信息
		String datacode=PutNullObj.putnull(data.get("datacode")).toUpperCase();//表名
		String elements="";
		if(data.get("elements")!=null){
			elements=PutNullObj.putnull(data.get("elements")).toUpperCase();//字段信息
		}//字段信息
		String mode=PutNullObj.putnull(data.get("mode"));//操作类型
		DBSession session = DataBaseUtil.getHibernateSession();
		Map<String,Object> mapHandle =(Map<String, Object>) session.createDySQLQuery("HandleShare.selectRow", data).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询用户是否有权限
		String rowid="1=0";
		if(mapHandle.get("rowid")!=null&&!"".equals(mapHandle.get("rowid"))){//判断用户是否有操作该行的权限
			StringBuffer sb = new StringBuffer();
			String[] temp = mapHandle.get("rowid").toString().split(",");
			for (int i = 0; i < temp.length; i++) {
			if (!"".equals(temp[i]) && temp[i] != null)
			  sb.append("'" + temp[i] + "',");
			}
			String result = sb.toString();
			String tp = result.substring(result.length() - 1, result.length());
			if (",".equals(tp))
				rowid = datacode+"_ID IN ("+result.substring(0, result.length() - 1)+")";
			else
				rowid =  result;
		}
		if("insert".equals(mode)){//如果是新增
			StringBuffer sb = new StringBuffer();
			String[] temp = elements.split(",");
			for (int i = 0; i < temp.length; i++) {
			if (!"".equals(temp[i]) && temp[i] != null)
			  sb.append(DataTypeTo.noSigntoType(":"+temp[i],temp[i],listType)+ ",");
			}
			String result = sb.toString();
			String tp = result.substring(result.length() - 1, result.length());
			if (",".equals(tp))
				ret = "INSERT INTO "+datacode+ "("+datacode+"_ID,"+elements+") VALUES (:UUID," +result.substring(0, result.length() - 1)+")";
			else
				ret =  result;
		}
		else if("update".equals(mode)){//如果是修改
			/*
			 * 解析条件
			 */
			ArrayList<Map<String,Object>> list=new ArrayList<Map<String,Object>>();
			DBSession ss=DataBaseUtil.getHibernateSession();
			Query qy=ss.createSQLQuery("select DISTINCT(name_item), name_en,(case when name_item=name_en then 1 else 0 end) as ifpass from com_class_item_rel where rescataid = '"+data.get("cid")+"' ORDER BY Length(name_en) desc");
			List<Map<String,Object>> ItemsEns=qy.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			for(int j = 0 ; j < ItemsEns.size() ; j++){//判断是否英文名和字段名不一样，是则进行替换参数内容
				String name_en = ItemsEns.get(j).get("name_en").toString().toUpperCase();
				String name_item = ItemsEns.get(j).get("name_item").toString().toUpperCase();
				if(data.get("term").toString().toUpperCase().contains(name_en)){
					data.put("term",replaceStringP(data.get("term").toString(),name_en,name_item));
				}
			}
			Map<String,Object> map=new HashMap<String,Object>();
			map.put("data", data.get("term"));
			map.put("data_item", "");
			map.put("usename", "analysisManyIn");
			map.put("dataAnalysis", "03");
			list.add(map);
			List<Map<String, Object>> ListResult=new ArrayList<Map<String, Object>>();
			for(int i =0; i < list.size() ; i++){//利用发射调用解析方法
				Class<ItemAnalysis> clz = ItemAnalysis.class;
				Method analysis = clz.getMethod(list.get(i).get("usename").toString(),new Class[]{HashMap.class,List.class});
				Object analysis_1 = analysis.invoke(new ItemAnalysis(), new Object[]{list.get(i),listType});
		        ListResult.add((Map<String, Object>) analysis_1);
			}
			String term=ListResult.get(0).get("retmsg")+"";
			String terms="";
			if(term!=null && !"null".equals(term) && !"".equals(term)){
				terms=" AND "+term;
			}
			StringBuffer sb = new StringBuffer();
			String[] temp = elements.split(",");
			for (int i = 0; i < temp.length; i++) {
			if (!"".equals(temp[i]) && temp[i] != null)
			  sb.append(temp[i] + "=" +DataTypeTo.noSigntoType(":"+temp[i],temp[i],listType)+ ",");
			}
			String result = sb.toString();
			String tp = result.substring(result.length() - 1, result.length());
			if (",".equals(tp)){
				if(!"".equals(terms)){
					terms =terms.substring(4);//去掉第一个AND
					ret = "UPDATE "+datacode+ " SET "+result.substring(0, result.length() - 1)+" WHERE "+terms;
				}
				else{
					ret = "UPDATE "+datacode+ " SET "+result.substring(0, result.length() - 1);
				}
				
			}
			else{
				ret =  result;
			}
		}
		else if("del".equals(mode)){//如果是删除
			/*
			 * 解析条件
			 */
			ArrayList<Map<String,Object>> list=new ArrayList<Map<String,Object>>();
			DBSession ss=DataBaseUtil.getHibernateSession();
			Query qy=ss.createSQLQuery("select DISTINCT(name_item), name_en,(case when name_item=name_en then 1 else 0 end) as ifpass from com_class_item_rel where rescataid = '"+data.get("cid")+"' ORDER BY Length(name_en) desc");
			List<Map<String,Object>> ItemsEns=qy.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			for(int j = 0 ; j < ItemsEns.size() ; j++){//判断是否英文名和字段名不一样，是则进行替换参数内容
				String name_en = ItemsEns.get(j).get("name_en").toString().toUpperCase();
				String name_item = ItemsEns.get(j).get("name_item").toString().toUpperCase();
				if(data.get("term").toString().toUpperCase().contains(name_en)){
					data.put("term",replaceStringP(data.get("term").toString(),name_en,name_item));
				}
			}
			Map<String,Object> map=new HashMap<String,Object>();
			map.put("data", data.get("term"));
			map.put("data_item", "");
			map.put("usename", "analysisManyIn");
			map.put("dataAnalysis", "03");
			list.add(map);
			List<Map<String, Object>> ListResult=new ArrayList<Map<String, Object>>();
			for(int i =0; i < list.size() ; i++){//利用发射调用解析方法
				Class<ItemAnalysis> clz = ItemAnalysis.class;
				Method analysis = clz.getMethod(list.get(i).get("usename").toString(),new Class[]{HashMap.class,List.class});
				Object analysis_1 = analysis.invoke(new ItemAnalysis(), new Object[]{list.get(i),listType});
		        ListResult.add((Map<String, Object>) analysis_1);
			}
			String term=ListResult.get(0).get("retmsg")+"";
			String terms="";
			if(term!=null  && !"null".equals(term) && !"".equals(term)){
				terms=" AND "+term;
			}
				ret = " FROM "+datacode+" WHERE "+rowid+terms;//仅提供后半段，因为需要同时查询ROWID和删除数据
		}
		return ret;
	}
	public static String replaceStringP(String source, String oldstring,   
			   String newstring){   
			Matcher m = Pattern.compile(oldstring, Pattern.CASE_INSENSITIVE).matcher(source);   
			String result=m.replaceAll(newstring); 
			return result; 
	}  
}
