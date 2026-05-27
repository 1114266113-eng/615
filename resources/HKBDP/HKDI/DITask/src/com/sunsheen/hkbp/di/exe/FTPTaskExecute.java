package com.sunsheen.hkbp.di.exe;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.UUID;

import com.sunsheen.hkbp.dataaccess.DataAccessUtils;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class FTPTaskExecute {
	public void execute(HashMap<String,Object> configInfo) throws Exception{
		SimpleDateFormat sdf=new SimpleDateFormat("yyyyMMdd");
		String currdate =sdf.format(new Date(System.currentTimeMillis()));
		DataAccessUtils utils = new DataAccessUtils();
		DBSession sessionJar = DataBaseUtil.getHibernateSession();
		String batch = UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32);
		String a  = this.getClass().getResource("/").getPath();
		String hdfs= Configs.get("CommonHdfs.hdfs");
		String store_dir=  Configs.get("CatalogHdfsRoot.root");
		utils.ftpAccess(configInfo.get("in_file_config_id").toString(), sessionJar.getSession(),
				a+Configs.get("DataInConfigs.dataInXMLPath"), Configs.get("DataInConfigs.ftpInVmName"), 
				a+Configs.get("DataInConfigs.dataInVmPath"), batch,hdfs+store_dir+configInfo.get("dataclassname").toString());
	}
}
