package com.sunsheen.hkbp.rs.catalog.publish.factorys;

import java.sql.Connection;
import java.sql.Statement;





import javax.servlet.http.HttpSession;

import com.sunsheen.hkbp.rs.catalog.publish.factorys.Velocity.Velocity;
import com.sunsheen.hkbp.rs.catalog.publish.factorys.bean.TableBean;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.security.login.Session;

public class DataBaseDDLUtils {

	public static String executeDDL(TableBean tableBean, String vmName,
			String vmNameErr, Connection conn) {
		String ret = "success";
		String tableSql = "";
		String tableErrSql = "";
		try {
			HttpSession session = Session.getHttpSession(); 
			String configPath = session.getServletContext().getRealPath("/"); 
			configPath=configPath.replaceAll("\\\\", "/").replaceAll("./deploy", "deploy");//获取WAR包部署路径
			tableSql = Velocity.getVmString(tableBean, Configs.get(vmName),
					configPath+Configs.get("VMPath.path"));
			System.out.println("DDLtableSql"+tableSql);
			/*tableErrSql = Velocity.getVmString(tableBean,
					Configs.get(vmNameErr), configPath+Configs.get("VMPath.path"));*/

		} catch (Exception e1) {
			e1.printStackTrace();
			return e1.getMessage();
		}
		// 分割字符串，因为JDBCoracle不支持";"。
		//String both = tableSql + tableErrSql;
		String[] boths = tableSql.split(";");
		try {
			if (boths[0] != null && boths[0].length() != 0&& !"".equals(boths[0])) {
				Statement st = conn.createStatement();
				conn.setAutoCommit(false);
				for (int i = 0; i < boths.length; i++) {
					boths[i] = boths[i].replaceAll("\r\n", "");// 去掉多余字符串
					if (boths[i] != null && boths[i].length() != 0&& !"".equals(boths[i]))
						st.addBatch(boths[i]);
				}
				st.executeBatch();
				st.clearBatch();
				st.close();
				conn.setAutoCommit(true);
			}
		} catch (Exception e) {
			e.printStackTrace();
			return e.getMessage();
		}
		return ret;
	}

	public static String executeDDLB(TableBean tableBean, String vmName,
			String vmNameErr, DBSession InSession) {
		String ret = "success";
		String tableSql = "";
		String tableErrSql = "";
		try {
			tableSql = Velocity.getVmString(tableBean, Configs.get(vmName),
					Configs.get("VMPath.path"));
			tableErrSql = Velocity.getVmString(tableBean,
					Configs.get(vmNameErr), Configs.get("VMPath.path"));
		} catch (Exception e1) {
			e1.printStackTrace();
			return "fail";
		}
		System.out.println("打印sql语句" + tableSql);
		InSession.beginTransaction();
		try {

			if (tableSql != null && tableSql.length() != 0
					&& !"".equals(tableSql)) {
				InSession.createSQLQuery(tableSql).executeUpdate();
			}

			if (tableErrSql != null && tableErrSql.length() != 0
					&& !"".equals(tableErrSql)) {
				InSession.createSQLQuery(tableErrSql).executeUpdate();
			}
		} catch (Exception e) {
			InSession.rollback();
			return "fail";
		}
		InSession.commit();
		return ret;
	}
}
