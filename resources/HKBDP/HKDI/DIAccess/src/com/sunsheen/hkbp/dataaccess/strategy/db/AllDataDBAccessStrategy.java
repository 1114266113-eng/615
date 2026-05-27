package com.sunsheen.hkbp.dataaccess.strategy.db;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.velocity.VelocityContext;
import org.hibernate.Session;
import org.hibernate.transform.Transformers;

import com.sunsheen.hearken.common.commondb.CommonDBUtils;
import com.sunsheen.hkbp.dataaccess.common.bean.DBConfigConnect;
import com.sunsheen.hkbp.dataaccess.common.bean.FieldMappingConfig;
import com.sunsheen.hkbp.dataaccess.common.bean.InDBConfigConnect;
import com.sunsheen.hkbp.dataaccess.common.bean.OutDBConfigConnect;
import com.sunsheen.hkbp.dataaccess.db.bean.DBConfig;
import com.sunsheen.hkbp.dataaccess.strategy.AccessExecuteEntity;
import com.sunsheen.hkbp.dataaccess.strategy.IDataAccessStrategy;
import com.sunsheen.hkbp.dataaccess.strategy.kettle.KettleAccessExecuteEntity;
import com.sunsheen.hkbp.di.common.db.DBUtils;

/**
 * 数据库时间戳接入策略类
 * @author dengyuping
 *
 */
public class AllDataDBAccessStrategy implements IDataAccessStrategy {

	private DBConfig config = null;//数据接入配置实体
	private String configId;
	private Session session;
	private String hdfsDirPath;
	private String vmName;
	private String vmPath;
	private String xmlPath;
	private String batch;
	
	public AllDataDBAccessStrategy(String config_id, Session session,
			String hdfsDirPath, String vmName, String vmPath, String xmlPath,String batch) {
		// TODO 自动生成的构造函数存根
		this.configId = config_id;
		this.session = session;
		this.hdfsDirPath = hdfsDirPath;
		this.vmName = vmName;
		this.vmPath = vmPath;
		this.xmlPath = xmlPath;
		this.batch = batch;
	}

	public AccessExecuteEntity strategyInterface() throws Exception {
		// TODO 自动生成的方法存根
		KettleAccessExecuteEntity entity = new KettleAccessExecuteEntity();
		try{
		initConfig();//配置信息实体装配
		VelocityContext velocityContext = new VelocityContext();
		velocityContext.put("config", this.config);
		entity.generateVM(velocityContext, this.vmName+".vm",this.xmlPath+this.configId+".xml",vmPath);
		}catch(Exception e){
			e.printStackTrace();
		}
		return entity;
	}

	//初始化config实体
	public void initConfig() throws Exception{
		//根据注解从数据库中取出相应的值
		try{
//		this.config = (DBConfig) this.session.get(DBConfig.class, this.configId);
		String sql = "SELECT in_db_config_id,in_db_config_name,target_connect_id, target_table_name,dataclassid,dataclassname,source_connect_id,source_table_name,incremental,incremental_type, incremental_field,is_contain_file,file_fileds,username,passwd,repetition_strategy"
			     +" FROM in_db_config where in_db_config_id ='"+this.configId+"'";
						DBConfig dbcfg = (DBConfig) this.session.createSQLQuery(sql).setResultTransformer(Transformers.aliasToBean(DBConfig.class)).uniqueResult();
						if(dbcfg==null){
							throw new Exception("未查询到相关配置信息！");
						}
						String targetConnectId = dbcfg.getTarget_connect_id();
						DBConfigConnect source = new DBConfigConnect();
						InDBConfigConnect source1 = new InDBConfigConnect();
						source =initDbConnect(dbcfg.getSource_connect_id(),this.session);
						DBConfigConnect target= new DBConfigConnect();
						OutDBConfigConnect target1= new OutDBConfigConnect();
						target=initDbConnect(dbcfg.getSource_connect_id(),this.session);
						copyProperties(source,source1);
						copyProperties(target,target1);
						dbcfg.setConnect(source1);
						dbcfg.setTarConnect(target1);
						String mappingsql ="SELECT in_config_fieldmapping_id,in_db_config_id,inway,source_field,source_field_name,source_field_type,source_field_length,target_field,target_field_name,target_field_type,target_field_length FROM in_config_fieldmapping"
								+ " where in_db_config_id = '"+this.configId+"'";
						List<FieldMappingConfig> fieldMapList = this.session.createSQLQuery(mappingsql).setResultTransformer(Transformers.aliasToBean(FieldMappingConfig.class)).list();
						Set<FieldMappingConfig> fieldMapSet = new HashSet<>(fieldMapList);
						dbcfg.setFieldMapList(fieldMapSet);
						this.config = dbcfg;
		}catch(Exception e4){
			System.out.println("DBIN-初始化实体失败！请检查！");
			throw new Exception("初始化任务配置实体失败！");
		}
		if(this.config == null){
			System.out.println("DBIN-初始化实体失败！请检查！");
			throw new Exception("初始化任务配置实体失败！");
		}
		this.config.setBatch(this.batch);
		//this.config.setHdfsDirPath(this.hdfsDirPath);
		//初始化一些参数
		this.config.initDBConfig();
	}
	public static DBConfigConnect initDbConnect(String connectId,Session session){
		String sql = "select connect_id,application_type,database_type,connect_method,connect_name,database_name,db_server_ip,db_server_port,db_username,db_password,database_driver from db_config_connect where connect_id='"+connectId+"'";
		DBConfigConnect connect =(DBConfigConnect) session.createSQLQuery(sql).setResultTransformer(Transformers.aliasToBean(DBConfigConnect.class)).uniqueResult();
		HashMap param = (HashMap) session.createSQLQuery(sql).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		CommonDBUtils dbutil = new CommonDBUtils();
		try {
			connect.setDb_url(dbutil.getUrl(param));
			connect.setConn(dbutil.getDBConnection(param));
		} catch (Exception e) {
			e.printStackTrace();
		} 
		return connect;
	}
	public static void copyProperties(DBConfigConnect source, DBConfigConnect target) {
		try {
			target.setConnect_id(source.getConnect_id());
			target.setApplication_type(source.getApplication_type());
			target.setDatabase_type(source.getDatabase_type());
			target.setConnect_method(source.getConnect_method());
			target.setConnect_name(source.getConnect_name());
			target.setDatabase_name(source.getDatabase_name());
			target.setDb_server_ip(source.getDb_server_ip());
			target.setDb_server_port(source.getDb_server_port());
			target.setDb_username(source.getDb_username());
			target.setDb_password(source.getDb_password());
			target.setDb_url(source.getDb_url());
			target.setDatabase_driver(source.getDatabase_driver());
			target.setConn(source.getConn());
		} catch (Exception e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
		}
	    }
}
