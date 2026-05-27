package com.sunsheen.hkbp.dataaccess.strategy.ftp;



import java.io.IOException;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;

import org.apache.velocity.VelocityContext;
import org.hibernate.Session;

import com.sunsheen.hkbp.dataaccess.file.bean.InFileConfig;
import com.sunsheen.hkbp.dataaccess.strategy.AccessExecuteEntity;
import com.sunsheen.hkbp.dataaccess.strategy.IDataAccessStrategy;
import com.sunsheen.hkbp.dataaccess.strategy.kettle.KettleAccessExecuteEntity;

public class FTPAccessStrategy implements IDataAccessStrategy {
	protected String configId;
	private InFileConfig inFileConfig;
	private String xmlPath;
	private String vmName;
	private String vmPath;
	private Session session;
	private String batch;
	private String hdfsDirPath;

	public FTPAccessStrategy(String configId, Session session, 
			String xmlPath, String vmName, String vmPath,String batch,String hdfsDirPath) {
		this.configId = configId;
		this.session = session;
		this.xmlPath = xmlPath;
		this.vmName = vmName;
		this.vmPath = vmPath;
		this.batch = batch;
		this.hdfsDirPath = hdfsDirPath;
	}

	public void getInFTPConfig() throws IOException {
		this.inFileConfig = ((InFileConfig) this.session.get(InFileConfig.class,
				this.configId));
		this.inFileConfig.setBatch(this.batch);
		this.inFileConfig.setOutputPath(this.hdfsDirPath);
		this.inFileConfig.initConfig();
		System.out.println("directory" + this.inFileConfig);
		
	}

	public AccessExecuteEntity strategyInterface() throws Exception {
		KettleAccessExecuteEntity entity = new KettleAccessExecuteEntity();
		getInFTPConfig();
		VelocityContext velocityContext = new VelocityContext();
		velocityContext.put("config", this.inFileConfig);
		entity.generateVM(velocityContext, this.vmName+".vm",this.xmlPath+this.configId+".xml",vmPath);
		return entity;
	}
}
