package com.sunsheen.hkbp.dataaccess;

import org.hibernate.Session;

import com.sunsheen.hkbp.dataaccess.kettle.IDataAccessFactory;
import com.sunsheen.hkbp.dataaccess.kettle.db.KettleForDBAccessFactory;
import com.sunsheen.hkbp.dataaccess.kettle.ftp.KettleForFtpAccessFactory;
import com.sunsheen.hkbp.dataaccess.strategy.DataAccessContext;
import com.sunsheen.hkbp.dataaccess.strategy.db.AllDataDBAccessStrategy;
import com.sunsheen.hkbp.dataaccess.strategy.db.IncrementalDBAccessStrategy;
import com.sunsheen.hkbp.dataaccess.strategy.db.SqlTextDBAccessStrategy;
import com.sunsheen.hkbp.dataaccess.strategy.db.ViewDBAccessStrategy;
import com.sunsheen.hkbp.dataaccess.strategy.ftp.FTPAccessStrategy;
import com.sunsheen.hkbp.dataaccess.strategy.kettle.KettleDataAccessContext;

/**
 * 数据接入外部调用API
 * 
 * @author wangbiao
 *
 */
public class DataAccessUtils {
	public void incrementalDBAccess(String configId, Session session,
			String hdfsDirPath, String vmName, String vmPath, String xmlPath,String batch,String childTime) throws Exception{
		IDataAccessFactory factory = new KettleForDBAccessFactory();
		DataAccessContext context = new KettleDataAccessContext(
				new IncrementalDBAccessStrategy(configId, session,
						hdfsDirPath, vmName, vmPath, xmlPath,batch,childTime));
		factory.getDataAccess().access(context);
	}
	
	public void allDataDBAccess(String configId, Session session,
			String hdfsDirPath, String vmName, String vmPath, String xmlPath,String batch) throws Exception{
		try{
		IDataAccessFactory factory = new KettleForDBAccessFactory();
		DataAccessContext context = new KettleDataAccessContext(
				new AllDataDBAccessStrategy(configId, session,
						hdfsDirPath, vmName, vmPath, xmlPath,batch));
		factory.getDataAccess().access(context);
		}catch(Exception e){
			e.printStackTrace();
		}
	}
	
	/**
	 * sql语句查询采集方法
	 * @param configId
	 * @param session
	 * @param hdfsDirPath
	 * @param vmName
	 * @param vmPath
	 * @param xmlPath
	 * @param batch
	 * @throws Exception
	 */
	public void sqlTextDBAccess(String configId, Session session,
			String hdfsDirPath, String vmName, String vmPath, String xmlPath,String batch) throws Exception{
		IDataAccessFactory factory = new KettleForDBAccessFactory();
		DataAccessContext context = new KettleDataAccessContext(
				new SqlTextDBAccessStrategy(configId, session,
						hdfsDirPath, vmName, vmPath, xmlPath,batch));
		factory.getDataAccess().access(context);
	}
	
	/**
	 * view视图采集方法
	 * @param configId
	 * @param session
	 * @param hdfsDirPath
	 * @param vmName
	 * @param vmPath
	 * @param xmlPath
	 * @param batch
	 * @throws Exception
	 */
	public void ViewDBAccess(String configId, Session session,
			String hdfsDirPath, String vmName, String vmPath, String xmlPath,String batch) throws Exception{
		IDataAccessFactory factory = new KettleForDBAccessFactory();
		DataAccessContext context = new KettleDataAccessContext(
				new ViewDBAccessStrategy(configId, session,
						hdfsDirPath, vmName, vmPath, xmlPath,batch));
		factory.getDataAccess().access(context);
	}
	
	/**
	 * ftp文件接入入口方法
	 * @param taskid  			配置Id
	 * @param session			系统库的hibernate session
	 * @param xmlPath			生成的xml文件的路径
	 * @param vmName			转换xml文件所需要的模版文件名称
	 * @param vmPath			转换xml文件所需要的模版文件路径
	 * @param batch				当前数据采集的批次
	 * @param hdfsDirPath		hdfs文件存储路径
	 * @throws Exception
	 */
	public void ftpAccess(String taskid, org.hibernate.Session session,
			 String xmlPath, String vmName, String vmPath,
			String batch,String hdfsDirPath) throws Exception{
		IDataAccessFactory factory = new KettleForFtpAccessFactory();
		FTPAccessStrategy accessStratrgy = new FTPAccessStrategy(taskid,
				session,xmlPath, vmName, vmPath, batch,hdfsDirPath);
		DataAccessContext context = new KettleDataAccessContext(accessStratrgy);
		factory.getDataAccess().access(context);
		
	}
}
