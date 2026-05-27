package com.sunsheen.hkbp.dataaccess.kettle.ftp;

import java.util.Map;

import org.pentaho.di.core.exception.KettleXMLException;
import org.pentaho.di.job.Job;
import org.pentaho.di.job.JobMeta;
import org.pentaho.di.trans.Trans;
import org.pentaho.di.trans.TransMeta;

import com.sunsheen.hkbp.dataaccess.kettle.DataAccess;
import com.sunsheen.hkbp.dataaccess.strategy.DataAccessContext;
import com.sunsheen.hkbp.dataaccess.strategy.kettle.KettleAccessExecuteEntity;



public class KettleForFtpDataAccess implements DataAccess {

	public Map<String, Object> access(DataAccessContext context)
		throws Exception{
			long startTime = System.currentTimeMillis();
			KettleAccessExecuteEntity entity = (KettleAccessExecuteEntity)context.contextInterface();
			TransMeta transMeta = new TransMeta(entity.getExecutablePath());
			Trans trans = new Trans(transMeta);
			try{
				trans.execute(null);
				trans.waitUntilFinished();
				System.out.println("转换耗时："
					+ (System.currentTimeMillis() - startTime));
			}catch(Exception e){
				trans.stopAll();
				throw new Exception("异常！"+e.getMessage());
			}
			
			return null;
	}

}
