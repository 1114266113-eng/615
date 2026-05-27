package com.sunsheen.hkbp.dataaccess.kettle.db;

import java.util.Map;

import org.apache.log4j.FileAppender;
import org.apache.log4j.Logger;
import org.apache.log4j.SimpleLayout;
import org.pentaho.di.core.logging.KettleLogStore;
import org.pentaho.di.core.logging.LogLevel;
import org.pentaho.di.trans.Trans;
import org.pentaho.di.trans.TransMeta;

import com.sunsheen.hkbp.dataaccess.kettle.DataAccess;
import com.sunsheen.hkbp.dataaccess.strategy.DataAccessContext;
import com.sunsheen.hkbp.dataaccess.strategy.kettle.KettleAccessExecuteEntity;

public class KettleForDBDataAccess implements DataAccess {
	
	public Map<String, Object> access(DataAccessContext context)
			throws Exception{
		long startTime = System.currentTimeMillis();
		KettleAccessExecuteEntity entity = new KettleAccessExecuteEntity();
		try{
			Object result = context.contextInterface();
			entity = (KettleAccessExecuteEntity)context.contextInterface();
		}catch(Exception e1){
			throw new Exception(e1);
		}
		//System.setProperty("KETTLE_PLUGIN_BASE_FOLDERS", "/home/jboss-4.2.2-hearken/server/default/deploy/HKBDST.war/WEB-INF/lib/kettleplugin");
		System.out.println("begin-transMeta-->");
		TransMeta transMeta = new TransMeta(entity.getExecutablePath());
		Trans trans = new Trans(transMeta);
		//trans.setLogLevel(LogLevel.DETAILED);
		try{
			trans.execute(null);
			trans.waitUntilFinished();
			// 抛出异常
			if(trans.getErrors() > 0) {
				String[] errMsgList = KettleLogStore.getAppender().getBuffer(trans.getLogChannelId(), false).toString().split("\n\r\n"); 
				String errMsg=errMsgList[0];
				
				 
				 
				 
//				System.out.println("---the error is:[[["+errMsg+"]]]");
				throw new Exception(errMsg);  
			}else{
//				String logText = KettleLogStore.getAppender().getBuffer().toString();
//				KettleLogStore.getAppender().clear();
			}
			System.out.println("转换耗时："
					+ (System.currentTimeMillis() - startTime));
		}catch(Exception e){
//			String logText = KettleLogStore.getAppender().getBuffer().toString();
//			KettleLogStore.getAppender().clear();
			//e.printStackTrace();
			trans.stopAll();
			throw new Exception("异常！"+e.getMessage());
		}finally{
			//对日志进行保存？
//			String logText = KettleLogStore.getAppender().getBuffer().toString();
//			KettleLogStore.getAppender().clear();
			
		}
			
			return null;
	}
}
