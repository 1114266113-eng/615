package com.sunsheen.hkbdp.hkdshare.serviceconfig.serviceAnalysis;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.IdsDataBaseUtil;
public class DataTypeTo {
	private  List<Map<String,Object>> listType = new ArrayList<Map<String,Object>>();//结果列表
	public  void setList(List<Map<String,Object>> listType2) {
		listType = listType2;
	}
	public  List<Map<String,Object>> getList() {
		return listType;
	}
	public static String toType(String data,String data_item,List<Map<String,Object>> listType) {
		String space=Configs.get("Database.choose");//获取模式
		String ret="\'"+data+"\'";
		DBSession session = IdsDataBaseUtil.getHibernateSession();
		Map<String,Object> datas=new HashMap<String,Object>();
		datas.put("data",data);
		datas.put("data_item",data_item);
		if("oracle".equals(space)){//时间格式的格式化
//			listType=session.createDySQLQuery("DataAnalysis.getTypeOracle", datas).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			for(int i = 0 ; i < listType.size() ; i++){
				Map<String, Object> types = listType.get(i);
				String datetype=types.get("datetype").toString().toUpperCase();
				if(data_item.toUpperCase().equals(types.get("name_item"))){
					if("DATE".equals(datetype) || "TIMESTAMP".equals(datetype)){
						ret="TO_DATE("+ret+",\'YYYY-MM-DD hh24:mi:ss\')";
						break;
					}
				}
				else if(data_item.contains(".")){
					if(data_item.toUpperCase().substring(data_item.indexOf(".")+1).equals(types.get("name_item"))){
						if("DATE".equals(datetype) || "TIMESTAMP".equals(datetype)){
							ret="TO_DATE("+ret+",\'YYYY-MM-DD hh24:mi:ss\')";
							break;
						}
					}
				}
			}
		}
		else if("postgre".equals(space)){
//			listType=session.createDySQLQuery("DataAnalysis.getTypePostgre", datas).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		}
		return ret;
	}
	public static String noSigntoType(String data,String data_item,List<Map<String,Object>> listType) {
		String space=Configs.get("Database.choose");//获取模式
		String ret=data;
		DBSession session = IdsDataBaseUtil.getHibernateSession();
		Map<String,Object> datas=new HashMap<String,Object>();
		datas.put("data",data);
		datas.put("data_item",data_item);
		if("oracle".equals(space)){//时间格式的格式化
//			listType=session.createDySQLQuery("DataAnalysis.getTypeOracle", datas).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			for(int i = 0 ; i < listType.size() ; i++){
				Map<String, Object> types = listType.get(i);
				String datetype=types.get("datetype").toString().toUpperCase();
				if(data_item.toUpperCase().equals(types.get("name_item"))){
					if("DATE".equals(datetype) || "TIMESTAMP".equals(datetype)){
						ret="TO_DATE("+ret+",\'YYYY-MM-DD hh24:mi:ss\')";
						break;
					}
				}
				else if(data_item.contains(".")){
					if(data_item.toUpperCase().substring(data_item.indexOf(".")+1).equals(types.get("name_item"))){
						if("DATE".equals(datetype) || "TIMESTAMP".equals(datetype)){
							ret="TO_DATE("+ret+",\'YYYY-MM-DD hh24:mi:ss\')";
							break;
						}
					}
				}
			}
		}
		else if("postgre".equals(space)){
//			listType=session.createDySQLQuery("DataAnalysis.getTypePostgre", datas).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		}
		return ret;
	}
	public static String noSignENtoType(String name_en,List<Map<String,Object>> listType) {
		String space=Configs.get("Database.choose");//获取模式
		String ret=name_en;
		DBSession session = IdsDataBaseUtil.getHibernateSession();
		Map<String,Object> datas=new HashMap<String,Object>();
		datas.put("name_en",name_en);
		if("oracle".equals(space)){//时间格式的格式化
//			listType=session.createDySQLQuery("DataAnalysis.getENTypeOracle", datas).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			for(int i = 0 ; i < listType.size() ; i++){
				Map<String, Object> types = listType.get(i);
				String datetype=types.get("datetype").toString().toUpperCase();
				if(name_en.toUpperCase().equals(types.get("name_item"))){
					if("DATE".equals(datetype) || "TIMESTAMP".equals(datetype)){
						ret="TO_CHAR("+ret+",\'YYYY-MM-DD hh24:mi:ss\')";
						break;
					}
					else if("CLOB".equals(datetype)){
						ret="dbms_lob.substr("+ret+", 4000, 1)";
						break;
					}
				}
				else if(name_en.contains(".")){
					if(name_en.toUpperCase().substring(name_en.indexOf(".")+1).equals(types.get("name_item"))){
						if("DATE".equals(datetype) || "TIMESTAMP".equals(datetype)){
							ret="TO_CHAR("+ret+",\'YYYY-MM-DD hh24:mi:ss\')";
							break;
						}
						else if("CLOB".equals(datetype)){
							ret="dbms_lob.substr("+ret+", 4000, 1)";
							break;
						}
					}
				}
			}
		}
		else if("postgre".equals(space)){
		}
		return ret;
	}
	public static String enToitem(String name_en,List<Map<String,Object>> listType) {
		String ret=name_en;
		for(int i = 0 ; i < listType.size() ; i++){
			Map<String, Object> types = listType.get(i);
			if(name_en.toUpperCase().equals(types.get("name_item"))){
				ret=types.get("name_en").toString();
				break;
			}
		}
		return ret;
	}
}
