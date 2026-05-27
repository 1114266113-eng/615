package com.sunsheen.hkbp.di.common.db;



import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hkbp.dataaccess.common.util.PublicVariables;
import com.sunsheen.jfids.bigplus.common.connection.ConnectionConfig;
import com.sunsheen.jfids.bigplus.common.connection.ConnectionUtils;
import com.sunsheen.jfids.system.database.DBSession;


/**
 * 数据接入-数据库连接统一管理类
 * @author Administrator
 *
 */
@Name("com.sunsheen.hkbp.di.common.db.DBUtils")
public  class DBUtils {
	
	
	public ConnectionConfig c_config = null;
	public Connection conn = null;
	
	/**
	 * 测试连接
	 * @throws Exception 
	 */
	@WebRemote
	public HashMap<String, Object> getConnection(HashMap<String, Object> formData) throws Exception {
		HashMap<String, Object> retMap = new HashMap<String, Object>();
		try {
			conn =getDBConnection(formData);
			retMap.put("retcode", 1);
			retMap.put("retmsg", "连接成功！");
		} catch (Exception e) {
			e.printStackTrace();
			retMap.put("retcode", 0);
			retMap.put("retmsg", "连接失败,失败原因 "+e.getMessage());
		} finally {
			returnConnection();
		}
		return retMap;
	}
	
	/**
	 * 获得连接池中的对应的连接
	 * @param dbData
	 * @return
	 * @throws InstantiationException
	 * @throws IllegalAccessException
	 * @throws ClassNotFoundException
	 * @throws SQLException
	 */
	public Connection getDBConnection(HashMap dbData) throws InstantiationException,
	IllegalAccessException, ClassNotFoundException, SQLException {
		c_config = new ConnectionConfig(dbData.get("database_driver").toString(),
				getUrl(dbData).toString(), dbData.get("db_username").toString(), dbData.get("db_password").toString());
		if (PublicVariables.DATABASE_TYPE_ORACLE.equals(dbData.get("database_type"))) {
			conn = ConnectionUtils.getOracleConnection(c_config);
		} else if (PublicVariables.DATABASE_TYPE_MYSQL.equals(dbData.get("database_type"))) {
			conn = ConnectionUtils.getMySQLConnection(c_config);
		} else if (PublicVariables.DATABASE_TYPE_SQLSERVER.equals(dbData.get("database_type"))) {
			conn = ConnectionUtils.getSQLServerConnection(c_config);
		} else if (PublicVariables.DATABASE_TYPE_POSTGRESQL.equals(dbData.get("database_type"))) {
			conn = ConnectionUtils.getPostgreSQLConnection(c_config);
		}
		return conn;
	}
	
	public String getUrl(HashMap dbData) {
		String url = "";
		if (PublicVariables.DATABASE_TYPE_ORACLE.equals(dbData.get("database_type"))) {
			url = "jdbc:oracle:" + "thin:@" + dbData.get("db_server_ip") + ":"
					+ dbData.get("db_server_port") + ":" + dbData.get("database_name");
		} else if (PublicVariables.DATABASE_TYPE_MYSQL.equals(dbData.get("database_type"))) {
			url = "jdbc:mysql:" + "//" + dbData.get("db_server_ip") + ":"
					+ dbData.get("db_server_port") + "/" + dbData.get("database_name");
		} else if (PublicVariables.DATABASE_TYPE_SQLSERVER.equals(dbData.get("database_type"))) {
			url = "jdbc:microsoft:sqlserver://"+ dbData.get("db_server_ip") +":"+ dbData.get("db_server_port") +";DatabaseName="+ dbData.get("database_name");
		} else if (PublicVariables.DATABASE_TYPE_POSTGRESQL.equals(dbData.get("database_type"))) {
			url = "jdbc:postgresql://"+ dbData.get("db_server_ip") +":"+ dbData.get("db_server_port") +"/"+ dbData.get("database_name");
		}
		return url;
	}
	/**
	 * 返回连接到连接池中
	 * @throws Exception 
	 */
	public void returnConnection() throws Exception {
		ConnectionUtils.returnConnection(c_config, conn);
	}
	
	/**
	 * 获得所选择源数据库的表信息
	 * @param formData
	 * @return
	 * @throws Exception
	 */
	@WebRemote
	public List<Map<String,Object>> getFields(HashMap<String, Object> formData) throws Exception{
		List<Map<String,Object>> list = new ArrayList();
		try {
			conn =getDBConnection(formData);
			System.out.println(conn);
			DatabaseMetaData meta = conn.getMetaData(); 
			String[] types = {"TABLE"}; 
			ResultSet rs = null;
			PreparedStatement pre = null;
			if(PublicVariables.DATABASE_TYPE_ORACLE.equals(formData.get("database_type"))){
				String getTableSql = "select '1'as a,'2' as b,table_name from user_tables";
				try {
					pre = conn.prepareStatement(getTableSql);
					rs = pre.executeQuery();
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
			else{
				rs=meta.getTables(null, null, "%", types);
			}
			while(rs.next()){
				Map<String, Object> param = new HashMap<String, Object>();
				param.put("code", rs.getString(3));
				param.put("text", rs.getString(3));
				list.add(param);
			}
			System.out.println("list:"+list);
		} catch (Exception e) {
			e.printStackTrace();
		} finally{
			returnConnection();
		}
		return list;
	}
	
	/**
	 * 获得指定的表的字段信息
	 * @param datas
	 * @return
	 * @throws Exception 
	 */
	
	@WebRemote
	public List<Map<String, Object>> getDatas(HashMap<String, Object> datas) throws Exception{
		System.out.println("getDatas()="+datas);
		HashMap<String, Object> retMap = new HashMap<String, Object>();
		List<Map<String,Object>> ResultList=new ArrayList<Map<String,Object>>();
		try {
			datas.put("orclType", "1");
			conn =getDBConnection(datas);
			DatabaseMetaData dbMeta = conn.getMetaData(); 
			
			//得到数据表的主键 （ID）
			ResultSet pkRSet;
			//if("1".equals(datas.get("type"))){
			if(PublicVariables.DATABASE_TYPE_ORACLE.equals(datas.get("database_type"))){
				String getPrimarySql = "select cu.* from user_cons_columns cu, user_constraints au where cu.constraint_name = au.constraint_name "
						+ "and au.constraint_type = 'P' and au.table_name = '"+datas.get("dbTableId")+"'";
				pkRSet = conn.prepareStatement(getPrimarySql).executeQuery();
			}
			else{
				pkRSet = dbMeta.getPrimaryKeys(null, null, datas.get("dbTableId").toString()); 
			}
			List<Map<String,Object>> pkResult=new ArrayList<Map<String,Object>>();			
			
			int i = 0;
			while( pkRSet.next() ) { 
				Map<String, Object> param = new HashMap<String, Object>();
			
				param.put("pk", pkRSet.getObject(4).toString());
				pkResult.add(i, param);
				i++;
			}
			System.out.println("==============================="+pkResult);
			int m = 0;
			ResultSet res;
			//if("1".equals(datas.get("type"))){
			if(PublicVariables.DATABASE_TYPE_ORACLE.equals(datas.get("database_type"))){
				String getColumnSql = "select t.*,t.data_type as TYPE_NAME,t.data_length as COLUMN_SIZE,c.COMMENTS as REMARKS "
						+ "from user_tab_columns t,user_col_comments c where t.table_name = c.table_name "
						+ "and t.column_name = c.column_name and t.table_name = '"+datas.get("dbTableId")+"'";
				res = conn.prepareStatement(getColumnSql).executeQuery();
			}
			else{
				res = dbMeta.getColumns(null, null, datas.get("dbTableId").toString(), "%");
			}
			
			 while (res.next()){  
                 String tableName = res.getString("TABLE_NAME");//表名  
                 String columnName = res.getString("COLUMN_NAME");//列名  
                 String dataTypeName = res.getString("TYPE_NAME");//字段类型名称  
                 int columnSize = res.getInt("COLUMN_SIZE");//列大小  
                 String remarks = res.getString("REMARKS");//列描述
                 if(remarks==null){
                	 remarks="";
                 }
                 String ispk = "00";//是否是主键
                 for(int j = 0 ; j <pkResult.size() ; j ++){
                	 Map<String, Object> param = new HashMap<String, Object>();
                	 param=pkResult.get(j);
                	 if (columnName.equals(param.get("pk").toString())){
                		 ispk = "01";
                	 }
                 }
                 Map<String, Object> resultMap = new HashMap<String, Object>();
                 resultMap.put("tablename_en",tableName);
                 resultMap.put("name_item",columnName);
                 resultMap.put("ispk",ispk);
                 resultMap.put("datatype",dataTypeName);
                 resultMap.put("length",columnSize);
                 resultMap.put("remarks",remarks);
                
                 ResultList.add(m,resultMap);
                 m++;
			 }
			
			System.out.println(ResultList);
			retMap.put("retcode", 1);
			retMap.put("retmsg", "数据库连接成功！");
		} catch (Exception e) {
			e.printStackTrace();
			retMap.put("retcode", 0);
			retMap.put("retmsg", "数据库信息或表名有误 ");
		}finally{
			returnConnection();
		}
		//将结果和返回信息存放在一个list中
		Map<String, Object> resultAllMap = new HashMap<String, Object>();
		List<Map<String,Object>> resultAllList=new ArrayList<Map<String,Object>>();

		resultAllMap.put("retInfo",retMap);
		resultAllMap.put("resultInfo", ResultList);
		resultAllList.add(0,resultAllMap);
		System.out.println(resultAllList);
		
		return resultAllList;
	}
}
