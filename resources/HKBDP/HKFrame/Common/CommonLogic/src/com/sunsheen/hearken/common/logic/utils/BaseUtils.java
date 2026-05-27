package com.sunsheen.hearken.common.logic.utils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.SQLQuery;
import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.system.base.composite.dao.IDao;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.CommonUtil;

public class BaseUtils {
	public static final IDao dao = CommonUtil.getServiceFromScaDomain("DaoComponent",IDao.class);
	private static Map<String, Object> dataBaseTableFiledMemos;
	public static boolean isLogAble = true;
	/*Mysql下：*/
	//查询所有表
	//select table_schema,table_name from information_schema.tables where table_schema='ams'
	//根据表名查询字段名、字段类型、备注
	//SELECT COLUMN_NAME, DATA_TYPE, COLUMN_COMMENT FROM information_schema.columns WHERE table_name = 'account'
	/*Oracle下：*/
	//查询所有表
	
	//根据表名查询字段名、字段类型、备注
	//select COLUMN_NAME, COMMENTS  from all_col_comments  where Table_Name='$P.table_name'  order by column_name
	
	public static Map<String, Object> getDataBaseTableFiledMemos() {
		if (dataBaseTableFiledMemos == null) {
			dataBaseTableFiledMemos = new HashMap<String, Object>();
			String tableStr = Configs.get("SSFRAMECommonConfig.logTables");  //需要记录日志的表
			String db = Configs.get("SSFRAMECommonConfig.logDB");  //当前数据库类型
			SQLQuery query = null ;
			Map<String, Object> param = new HashMap<String, Object>();
			DBSession session = (DBSession) dao.getSession();
			String [] tables = tableStr.split(",");
			try {
				for (int i = 0; i < tables.length; i++) {
					//执行数据字典查询
					if (db != null) {
						param.put("table_name", tables[i]);
						if ("mysql".equalsIgnoreCase(db)) {
							//query = session.createSQLQuery("Handle.selectFieldAndMemoByMySQL");
							query = session.createDySQLQuery("Handle.selectFieldAndMemoByMySQL", param);
						} else if ("oracle".equalsIgnoreCase(db)) {
							//query = session.createSQLQuery("Handle.selectFieldAndMemoByOracle");
							query = session.createDySQLQuery("Handle.selectFieldAndMemoByMySQL", param);
						}
						List<Map> listMap = query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
						System.out.println(listMap);
						Map filedMap = new HashMap();
						for (int j = 0; j < listMap.size(); j++) {
							Map map = listMap.get(j);
							if("".equals((String)map.get("comments"))){							
								filedMap.put(map.get("column_name"),map.get("column_name"));
							}else{
								filedMap.put(map.get("column_name"),map.get("comments"));
							}
							//filedMap.put(map.get("column_name"), map.get("comments")==null?map.get("column_name"):map.get("comments"));
						}
						dataBaseTableFiledMemos.put(tables[i], filedMap);
					} else {
						isLogAble = false;
						System.out.println("请配置数据库类型");
						return null;
					}
				} 
				System.out.println("需要记录日志的所有表的字段及备注信息："+dataBaseTableFiledMemos);
			} catch (Exception e) {
				isLogAble = false;
				System.out.println("当前数据库不支持日志功能");
				return null;
				//e.printStackTrace();
			}
		}
		return dataBaseTableFiledMemos;
	}

	public static String CheckDynamicInvoke(HashMap dynamicInvoke) throws Exception{
		if (dynamicInvoke != null && dynamicInvoke.size() > 0) {
			String isBefore = (String) dynamicInvoke.get(CommonUtils.DYNAMIC_ISBEFORE);
			String logicPath = (String) dynamicInvoke.get(CommonUtils.DYNAMIC_LOGICPATH);
			String logicType = (String) dynamicInvoke.get(CommonUtils.DYNAMIC_LOGICTYPE);
			
			if (isBefore == null || "".equals(isBefore)) {
				throw new Exception("isBefore不能为空!");
			}
			
			if (logicPath == null || "".equals(logicPath)) {
				throw new Exception("logicPath不能为空!");
			}
			
			if (logicPath == null || "".equals(logicPath)) {
				throw new Exception("logicPath不能为空!");
			}
		}
		return null;
	}
	
	/**
	 * 
	 * @author Len
	 * @since 2014-3-25 下午9:35:22
	 * @param strings
	 * @return
	 */
	public static HashMap<String, String> String2HashMap(String strings) {
		return String2HashMapByReplace(strings, ";", ",");
	}

	/**
	 * 
	 * @author Len
	 * @since 2014-3-25 下午9:35:18
	 * @param strings
	 * @param replaceStr
	 * @param replacedStr
	 * @return
	 */
	public static HashMap<String, String> String2HashMapByReplace(
			String strings, String replaceStr, String replacedStr) {
		HashMap<String, String> hashMap = new HashMap<String, String>();
		if (strings == null || "".equals(strings)) {
			return hashMap;
		}

		String[] splitString = strings.split(",");
		for (int i = 0; i < splitString.length; i = i + 2) {
			if (i + 1 == splitString.length) {
				hashMap.put(splitString[i], "");
				break;
			}
			if ((replacedStr != null && !"".equals(replacedStr))
					&& (replacedStr) != null && !"".equals(replacedStr)) {
				hashMap.put(splitString[i],
						splitString[i + 1].replaceAll(replaceStr, replacedStr));
			} else {
				hashMap.put(splitString[i], splitString[i + 1]);
			}
		}
		return hashMap;
	}

	public static boolean isTrue(String flag) {
		if ("1".equalsIgnoreCase(flag) || "y".equalsIgnoreCase(flag)
				|| "yes".equalsIgnoreCase(flag)) {
			return true;
		}
		return false;

	}

	public static boolean isSuccess(Object flag) {
		if (flag == null) {
			return false;
		}
		if (flag instanceof Integer) {
			int f = new Integer(flag.toString()).intValue();
			if (f == 1) {
				return true;
			} else {
				return false;
			}
		} else if (flag instanceof String) {
			if ("1".equalsIgnoreCase(flag.toString())
					|| "y".equalsIgnoreCase(flag.toString())
					|| "yes".equalsIgnoreCase(flag.toString())) {
				return true;
			} else {
				return false;
			}
		} else {
			return false;
		}

	}
}
