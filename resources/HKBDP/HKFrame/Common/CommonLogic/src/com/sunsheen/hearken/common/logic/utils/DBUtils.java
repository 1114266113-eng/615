package com.sunsheen.hearken.common.logic.utils;

import java.util.HashMap;
import java.util.List;

import org.jboss.seam.contexts.TestLifecycle;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.init.SystemInit;
import com.sunsheen.jfids.util.DataBaseUtil;

public class DBUtils {
	
	/**
	 * 保存数据至数据库
	 * @param sqlId 数据sqlID
	 * @param dbData 数据
	 * @return 执行结果（执行操作后，数据库受影响的行数,1:执行成功，0：执行失败)
	 * @throws Exception 可能的异常
	 */
	public static int saveData(DBSession session, String sqlId, HashMap<String, Object> dbData) throws org.hibernate.exception.ConstraintViolationException,org.hibernate.exception.SQLGrammarException,Exception {
		int result = 1;
		try {
			result=session.createDySQLQuery(sqlId, dbData).executeUpdate();
		} catch(org.hibernate.exception.ConstraintViolationException e1){
			result = 0;
			//e1.printStackTrace();
			throw e1;
		} catch (Exception e) {
			result = 0;
			e.printStackTrace();
			throw new Exception("数据保存失败，请检查！");
		}
		return result;
	}
	
	/**
	 * 从数据库序列中查询记录标识
	 * @return 记录标识
	 */
	public static String getRecordID() {
		String sql = "select D_RECORD_ID.nextval from dual";
		TestLifecycle.beginTest(SystemInit.getServletContext(), new HashMap<String, Object>());
		DBSession session=DataBaseUtil.getStatelessHibernateSession();
		List<Object> idList = session.createSQLQuery(sql).list();
		String recordID = idList.get(0).toString();
		
	//	String recordID = String.valueOf(((Math.random())*10000));
		return recordID;
	}
	
	public static List getDatas(String field, String value, String tableName) {
		List resultList = null;
		String sql = "select " + field + " from " + tableName + " where " + field + "='"+value+"'";
		DBSession session=DataBaseUtil.getStatelessHibernateSession();
		try {
			resultList = session.createSQLQuery(sql).list();
		} catch (Exception e) {
			e.printStackTrace();
		}
		return resultList;
	}
	
}
