package com.sunsheen.hkbp.rs.servicecommon;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.transform.Transformers;
import org.jboss.seam.contexts.TestLifecycle;

import com.sunsheen.jfids.system.base.composite.dao.IDao;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.init.SystemInit;
import com.sunsheen.jfids.util.CommonUtil;

public class QuerySQLUtil {
	
	
	public static String getListSql(Map<String, Object> config) {
		//select A.*,ROWNUM RN from (select * from tb_clinic_returned_acct ) A 
		String sql = "select A.* from ("+getBaseSql(config)+") A ";
		//进行分页
		System.out.println("======config:"+sql);
		
		String start =  "0";
		Object o = config.get("start");
		if (o != null && !"".equals(o)) {
			start = o.toString();
		}
		String end =  config.get("limit").toString();
		int endoracle = Integer.parseInt(start)+Integer.parseInt(end);
		String limits = "";
			limits = " limit "+end+" offset "+start;
//			limits = " where rownum<="+endoracle;
		    
		if (limits != null && !"".equals(limits)) {
			//sql ="select * from (" +sql+limits+") where RN>"+start;
			sql ="select * from (" +sql+limits+") a ";

		}
		Object b = config.get("order");
		if (b != null && !"".equals(b)) {
			sql += b.toString();
		}
		return sql;
	}
	
	public static String getCountSql(Map<String, Object> config) {
		String tableName = config.get("t").toString().toLowerCase();
		Object condition = config.get("condition");
		Object BLURQUERY = config.get("BLURQUERY");
		String sql = "";
//		if ((condition == null || "".equals(condition)) && (BLURQUERY == null || "".equals(BLURQUERY))) {
//			sql = "select reltuples from pg_class r where relkind = 'r' and relname = '"+tableName+"'";
//		} else {
			sql = getBaseSql(config);
			sql = "select count(*) from ("+sql+") a";
//		}
		return sql;
	}
	
	private static String getBaseSql(Map<String, Object> config) {
		String tableName = config.get("t").toString();
		Object condition = config.get("condition");
		Object BLURQUERY = config.get("BLURQUERY");
		String sql = "select * from " + tableName + " ";
		if (condition != null && !"".equals(condition)) {
			sql += condition + " ";
		}
		if (BLURQUERY != null && !"".equals(BLURQUERY)) {
			String p = " where ";
			TestLifecycle.beginTest(SystemInit.getServletContext(), new HashMap<String, Object>());
			IDao dao = CommonUtil.getServiceFromScaDomain("DaoComponent",IDao.class);
			DBSession s = (DBSession) dao.getSession();
			Map<String, Object> param = new HashMap<String, Object>();
			param.put("id", config.get("id"));
			List<Map<String, Object>> listMaps = s.createDySQLQuery(config.get("sqlid").toString(), param).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			for (int i = 0; i < listMaps.size(); i++) {
				Map<String, Object> map = listMaps.get(i);
				if (i == 0) {
					p += map.get("code") + " like '%" + BLURQUERY + "%'";
				} else {
					p += " or " + map.get("code") + " like '%" + BLURQUERY + "%'";
				}
			}
			sql = "select A.*,ROWNUM RN from (" + sql + ") A " + p;
		}
		System.out.println("基础sql:"+sql);
		return sql;
	}

}
