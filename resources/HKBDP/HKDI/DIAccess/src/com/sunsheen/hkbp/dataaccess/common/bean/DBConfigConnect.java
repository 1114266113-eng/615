package com.sunsheen.hkbp.dataaccess.common.bean;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;



import com.sunsheen.hkbp.dataaccess.common.util.PublicVariables;
/**
 * 数据库信息实体
 * @author wangbiao
 *
 */
@Entity(name = "DBConfigConnect")
@Table(name = "db_config_connect")
public class DBConfigConnect {
	private String connect_id;//连接id
	private String application_type;//连接方式
	private String database_type;//数据库类型
	private String connect_method;//连接类型
	private String connect_name;//连接名
	private String database_name;//数据库名
	private String db_server_ip;//数据库ip
	private String db_server_port;//数据库端口
	private String db_username;//用户名
	private String db_password;//密码
	private String database_driver;//数据库驱动
	private Connection conn = null;//数据库连接对象
	private String db_url;//数据库连接url
	
	@Id
	@Column(name = "connect_id")
	public String getConnect_id() {
		return connect_id;
	}
	public void setConnect_id(String connect_id) {
		this.connect_id = connect_id;
	}
	@Column(name = "application_type")
	public String getApplication_type() {
		return application_type;
	}
	public void setApplication_type(String application_type) {
		this.application_type = application_type;
	}
	@Column(name = "database_type")
	public String getDatabase_type() {
		return database_type;
	}
	public void setDatabase_type(String database_type) {
		this.database_type = database_type;
	}
	@Column(name = "connect_name")
	public String getConnect_name() {
		return connect_name;
	}
	public void setConnect_name(String connect_name) {
		this.connect_name = connect_name;
	}
	@Column(name = "database_name")
	public String getDatabase_name() {
		return database_name;
	}
	public void setDatabase_name(String database_name) {
		this.database_name = database_name;
	}
	@Column(name = "db_server_ip")
	public String getDb_server_ip() {
		return db_server_ip;
	}
	public void setDb_server_ip(String db_server_ip) {
		this.db_server_ip = db_server_ip;
	}
	@Column(name = "db_server_port")
	public String getDb_server_port() {
		return db_server_port;
	}
	public void setDb_server_port(String db_server_port) {
		this.db_server_port = db_server_port;
	}
	@Column(name = "db_username")
	public String getDb_username() {
		return db_username;
	}
	public void setDb_username(String db_username) {
		this.db_username = db_username;
	}
	@Column(name = "db_password")
	public String getDb_password() {
		return db_password;
	}
	public void setDb_password(String db_password) {
		this.db_password = db_password;
	}
	@Column(name = "database_driver")
	public String getDatabase_driver() {
		return database_driver;
	}
	public void setDatabase_driver(String database_driver) {
		this.database_driver = database_driver;
	}
	

	@Column(name = "connect_method")
	public String getConnect_method() {
		return connect_method;
	}
	public void setConnect_method(String connect_method) {
		this.connect_method = connect_method;
	}
	@Transient
	/**
	 * 获取数据库的url地址
	 * @return
	 */
	public String getDb_url() {
		String connect_method_str = ":";
		//ORACLE数据库存在SSID/服务名两种连接方式，不同方式下其url的格式不同
		if(PublicVariables.CONNECT_METHOD_SERVICENAME.equals(this.connect_method)){
			connect_method_str = "/";
		}
		if (PublicVariables.DATABASE_TYPE_ORACLE.equals(this.database_type)) {
			db_url = "jdbc:oracle:thin:@" + getDb_server_ip() + ":"
					+ getDb_server_port() + connect_method_str + getDatabase_name();
		} else if (PublicVariables.DATABASE_TYPE_MYSQL.equals(this.database_type)) {
			db_url = "jdbc:mysql://" + getDb_server_ip() + ":"
					+ getDb_server_port() + "/" + getDatabase_name();
		} else if (PublicVariables.DATABASE_TYPE_SQLSERVER.equals(this.database_type)) {
			db_url = "jdbc:sqlserver://" + getDb_server_ip() + ":"
					+ getDb_server_port() + ";DatabaseName="
					+ getDatabase_name();
		} else if (PublicVariables.DATABASE_TYPE_POSTGRESQL.equals(this.database_type)) {
			db_url = "jdbc:postgresql://" + getDb_server_ip() + ":"
					+ getDb_server_port() + "/" + getDatabase_name();
		}
		System.out.println("the db url is ="+db_url);
		return db_url;
	}
	public void setDb_url(String db_url) {
		this.db_url = db_url;
	}
	
	@Transient
	/**
	 * 获取JDBC连接
	 * @return
	 * @throws InstantiationException
	 * @throws IllegalAccessException
	 * @throws ClassNotFoundException
	 * @throws SQLException
	 */
	public Connection getConn() throws Exception {
		//2018-09-20  获取连接方式改造
		/*
		ConnectionConfig c_config = new ConnectionConfig(getDatabase_driver(),
				getDb_url(), getDb_username(), getDb_password());
		if (PublicVariables.DATABASE_TYPE_ORACLE.equals(this.database_type)) {
			this.conn = ConnectionUtils.getOracleConnection(c_config);
		} else if (PublicVariables.DATABASE_TYPE_MYSQL.equals(this.database_type)) {
			this.conn = ConnectionUtils.getMySQLConnection(c_config);
		} else if (PublicVariables.DATABASE_TYPE_SQLSERVER.equals(this.database_type)) {
			this.conn = ConnectionUtils.getSQLServerConnection(c_config);
		} else if (PublicVariables.DATABASE_TYPE_POSTGRESQL.equals(this.database_type)) {
			this.conn = ConnectionUtils.getPostgreSQLConnection(c_config);
		}
		return conn;
		*/
		Class.forName(getDatabase_driver());
		conn = DriverManager.getConnection(getDb_url(),
				getDb_username(), getDb_password());
		if(conn==null){
			System.out.println("获取连接为空:["+getDb_url()+"]["+getDb_username()+"]["+getDb_password());
		}
		return conn;
	}
	public void setConn(Connection conn) {
		this.conn = conn;
	}
	
	private void returnConnection() throws Exception {
		/*
		ConnectionConfig c_config = new ConnectionConfig(getDatabase_driver(),
				getDb_url(), getDb_username(), getDb_password());
		ConnectionUtils.returnConnection(c_config, this.conn);
		*/
		if(this.conn != null){
			this.conn.close();
		}
		
	}
	//--------------------
	@Transient
	public String getTablePrimary(String tablename) throws Exception {
		String sql = "";
		String primary = "";
		if ("ORACLE".equals(this.database_type)) {
			sql =

			"select cu.* from user_cons_columns cu, user_constraints au where cu.constraint_name = au.constraint_name and au.constraint_type = 'P' and au.table_name = '"
					+ tablename + "'";
		} else if ("MYSQL".equals(this.database_type)) {
			sql =
			/*		
			"select c.column_name as primary_key from information_schema.table_constraints as t,information_schema.tables as ts,information_schema.key_column_usage as c where t.table_name = ts.table_name and ts.table_name  = c.table_name and t.table_schema = '"
					+ getDatabase_name()
					+ "' and t.constraint_type = 'primary key'"
					+ "and  t.table_name = '" + tablename + "'";
					*/
			"select column_name as primary_key from information_schema.columns where table_name = '" + tablename + "' and table_schema = '"+getDatabase_name()+"' and column_key = 'PRI'";
		} else if ("SQLSERVER".equals(this.database_type)) {
			sql = "select b.column_name as primary_key from information_schema.table_constraints a inner join information_schema.constraint_column_usage b"
					+" on a.constraint_name = b.constraint_name"
					+" where a.constraint_type = 'PRIMARY KEY' and a.table_name = '"+tablename+"'";
		} else if ("POSTGRESQL".equals(this.database_type)||"KBDB".equals(this.database_type)) {
			sql =

			"select distinct pg_attribute.attname as primary_key from pg_constraint  inner join pg_class on pg_constraint.conrelid = pg_class.oid inner join pg_attribute on pg_attribute.attrelid = pg_class.oid and  pg_attribute.attnum = pg_constraint.conkey[1] where  pg_constraint.contype='p' and pg_class.relname ='"
					+ tablename.toLowerCase() + "'";
		}
		System.out.println("pryKeySql==" + sql);
		int resultCount = 0;
		try {
			PreparedStatement pre = getConn().prepareStatement(sql);
			ResultSet result = pre.executeQuery();
			while (result.next()) {
				resultCount++;
				if ("ORACLE".equals(this.database_type)) {
					primary = PublicVariables.ObjectToString(result.getObject(4));
				} else if (("MYSQL".equals(this.database_type))
						|| ("SQLSERVER".equals(this.database_type))
						|| ("POSTGRESQL".equals(this.database_type))
						|| ("KBDB".equals(this.database_type))) {
					//若多个主键时
					/*
					primary = PublicVariables.ObjectToString(result
							.getString("primary_key"));
					*/
					primary = (primary.equals(""))?(primary+PublicVariables.ObjectToString(result
							.getString("primary_key"))):((primary+",';',") + PublicVariables.ObjectToString(result
							.getString("primary_key")));
					//break;
				}
			}
		} catch (Exception e) {
			throw e;
		} finally {
			returnConnection();
		}
		if (("".equals(primary)) || ("" == primary)) {
			if ("ORACLE".equals(this.database_type)) {
				primary = "ROWID";
			}else{
				primary = "000";
			}
			/*
			else {
				throw new Exception(this.database_type + "--" + tablename
						+ "表没有主键！请检查！");
			}
			*/
		}else if(resultCount >1){
			if ("ORACLE".equals(this.database_type)) {
				primary = "ROWID";
			}
		}
		return primary;
	}

}
