package com.sunsheen.jfids.bigdata.hkdi.ssdi.commons;

import java.sql.SQLException;

import com.alibaba.druid.pool.DruidDataSource;
import com.alibaba.druid.pool.DruidPooledConnection;
import com.sunsheen.jfids.system.config.Configs;

public class SessionTools {
	
	private static String driverName;
	private static String url;
	private static String userName;
	private static String passwd;

	private static DruidDataSource dataSource = null;

	private static SessionTools sessionTools = null;

	private SessionTools() {
	}

	static {
		if (sessionTools == null) {
			init();
			getInstance();
		}
		dataSource = new DruidDataSource();
		dataSource.setDriverClassName(driverName);
		dataSource.setUsername(userName);
		dataSource.setPassword(passwd);
		dataSource.setUrl(url);
		dataSource.setInitialSize(10);
		dataSource.setMaxActive(50);
		dataSource.setMaxWait(60000);
		dataSource.setTestWhileIdle(true);
		dataSource.setTestOnBorrow(false);
		dataSource.setTestOnReturn(false);
		// 检测空闲连接频率
		dataSource.setTimeBetweenEvictionRunsMillis(300000);
		// dataSource.setValidationQuery("SELECT 'x'");
		// Oracle true，分库分表多的数据库 fasle
		dataSource.setPoolPreparedStatements(false);
	}

	public static SessionTools getInstance() {
		if (null == sessionTools) {
			sessionTools = new SessionTools();
		}
		return sessionTools;
	}

	private static void init() {
		driverName = Configs.get("DBCfg.driverName");
		url = Configs.get("DBCfg.url");
		userName = Configs.get("DBCfg.userName");
		passwd = Configs.get("DBCfg.passwd"); 
		/*driverName = "org.postgresql.Driver";
		url="jdbc:postgresql://172.18.130.101:5432/postgres";
		userName="gpadmin";
		passwd="gpadmin";*/
	}

	public static DruidPooledConnection getConnect() {
		DruidPooledConnection conn = null;
		try {
			conn = dataSource.getConnection();
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return conn;
	}

}
