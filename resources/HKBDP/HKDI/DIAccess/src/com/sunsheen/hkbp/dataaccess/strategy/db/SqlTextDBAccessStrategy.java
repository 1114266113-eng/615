package com.sunsheen.hkbp.dataaccess.strategy.db;

import org.apache.velocity.VelocityContext;
import org.hibernate.Session;

import com.sunsheen.hkbp.dataaccess.db.bean.DBConfig;
import com.sunsheen.hkbp.dataaccess.strategy.AccessExecuteEntity;
import com.sunsheen.hkbp.dataaccess.strategy.IDataAccessStrategy;
import com.sunsheen.hkbp.dataaccess.strategy.kettle.KettleAccessExecuteEntity;

/**
 * 数据库时间戳接入策略类
 * @author dengyuping
 *
 */
public class SqlTextDBAccessStrategy implements IDataAccessStrategy {

	private DBConfig config = null;//数据接入配置实体
	private String configId;
	private Session session;
	private String hdfsDirPath;
	private String vmName;
	private String vmPath;
	private String xmlPath;
	private String batch;
	
	public SqlTextDBAccessStrategy(String config_id, Session session,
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
		initConfig();//配置信息实体装配
		VelocityContext velocityContext = new VelocityContext();
		velocityContext.put("config", this.config);
		entity.generateVM(velocityContext, this.vmName+".vm",this.xmlPath+this.configId+".xml",vmPath);
		return entity;
	}

	//初始化config实体
	public void initConfig() throws Exception{
		//根据注解从数据库中取出相应的值
		try{
			
		this.config = (DBConfig) this.session.get(DBConfig.class, this.configId);
		}catch(Exception e4){
			throw new Exception(e4);
		}
		if(this.config == null){
			System.out.println("DBIN-初始化实体失败！请检查！");
			throw new Exception("初始化任务配置实体失败！");
		}
		this.config.setBatch(this.batch);
		//this.config.setHdfsDirPath(this.hdfsDirPath);
		//初始化一些参数
		this.config.initSqlTextDBConfig();
	}
}
