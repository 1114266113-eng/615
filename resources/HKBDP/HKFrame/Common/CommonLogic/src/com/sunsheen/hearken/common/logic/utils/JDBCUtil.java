package com.sunsheen.hearken.common.logic.utils;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * 获取jdbc连接
 * @author hewanli
 * 
 *
 */
public class JDBCUtil {
	
	 public static Connection getConnection(String driverName,String url,String username,String password){
	    	Connection conn = null;
	    	try{
	    		
	    		Class.forName(driverName);
				conn= DriverManager.getConnection (url,username, password);
	        }
	        catch(Exception e){
	        	System.out.println("数据库连接出错！"+e.getMessage());
	        	e.printStackTrace();
	        }
	        return conn;
	    }
		
		public void closeConn(Connection conn) 
		{
			try
			{
				if(conn!=null)
					conn.close();
			}
			catch(SQLException e)
			{
				System.out.println("Close Connection Error:"+e.toString());
			}	
		}
		public void closeStmt(Statement stmt)  
		{
			try
			{
				if(stmt!=null)
					stmt.close();
			}
			catch(SQLException e)
			{
				System.out.println("Close statement Error:"+e.toString());
			}	
		}
		public void closeRs(ResultSet rs) 
		{
			try
			{
				if(rs!=null)
					rs.close();
			}
			catch(SQLException e)
			{
				System.out.println("Close resultset Error:"+e.toString());
			}	
		}
}
