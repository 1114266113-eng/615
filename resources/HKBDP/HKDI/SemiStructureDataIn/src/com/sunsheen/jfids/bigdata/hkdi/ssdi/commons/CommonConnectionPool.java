package com.sunsheen.jfids.bigdata.hkdi.ssdi.commons;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;


import com.alibaba.druid.pool.DruidDataSource;

public class CommonConnectionPool {
	
	 
	private static Map<String,DruidDataSource> cacheJdbcMap;
	
	static{
		cacheJdbcMap = new HashMap<>();
	}
	
	public static Connection  getConnect(String driverName,String url,String username,
			String passwd,String dbType){
		String key = driverName+","+url+","+username+","+passwd+","+dbType;
		if(cacheJdbcMap.containsKey(key)){
			try {
				return cacheJdbcMap.get(key).getConnection();
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}else{
			DruidDataSource source = instantPool(driverName,url,username,passwd,dbType);
			try {
				return source.getConnection();
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		return null;
	}
	
	private static DruidDataSource instantPool(String driverName,String url,String username,
			String passwd,String dbType){
		DruidDataSource dataSource = new DruidDataSource();
		dataSource.setDriverClassName(driverName);
		dataSource.setUsername(username);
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
		String key = driverName+","+url+","+username+","+passwd+","+dbType;
		cacheJdbcMap.put(key, dataSource);
		return dataSource;
	}
	
}
