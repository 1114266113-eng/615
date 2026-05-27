package com.sunsheen.hearken.common.log;

import java.util.List;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;

import org.hibernate.SQLQuery;
import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.common.DataLog;
import com.sunsheen.jfids.log4j.Logger;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.util.DataBaseUtil;

public class DataLogUtils {
	private static Logger logger=Logger.getLogger(DataLogUtils.class);
	private static  LinkedBlockingQueue<DataLog> DataLogQueue=new LinkedBlockingQueue();
	private static  LinkedBlockingQueue<DataConditionLog> DataConditionLogQueue=new LinkedBlockingQueue();
	static {
		Thread dataLogThread=new Thread(new Runnable() {
			@Override
			public void run() {
				logger.info("begin dataLogThread...");
				while(true){
					try {
						DataLog dataLog=DataLogQueue.take();
						DataLogUtils.saveDataLog(dataLog);
					} catch (Throwable e) {
						logger.error("DataLogQueue take Object falied", e);
						e.printStackTrace();
					}
				}
			}
		});
		
		dataLogThread.setDaemon(false);
		dataLogThread.start();
		
		Thread dataConditionLog=new Thread(new Runnable() {
			@Override
			public void run() {
				logger.info("begin dataConditionLog...");
				while(true){
					try {
						DataConditionLog log=DataConditionLogQueue.take();
						DataLogUtils.saveDataConditionLog(log);
					} catch (Throwable e) {
						logger.error("DataConditionLogQueue take Object falied", e);
						e.printStackTrace();
					}
				}
			}
		});
		
		dataConditionLog.setDaemon(false);
		dataConditionLog.start();
	}
	/** 这是个非阻塞方法，可以放心调用.
	 * @param dbName 数据仓库  --JRK,GXK,JCK...
	 * @param dataName 数据名称  --资源目录名称
	 * @param table 表名
	 * @param rowid   数据rowid
	 * @param opType  操作类型--脱敏脱密，分析，数据接入
	 * @param describes 操作描述--
	 * @param status  操作状态
	 * @param opperson 操作人
	 */
	public static void saveLog(String dbName,String dataName,String table,String rowid,String opType,String describes,String status,String opperson){
		if("".equals(opperson)||opperson==null)
		{
			if(Session.getCurrUser()!=null)
				opperson=Session.getCurrUser().getUsername();
		}
		boolean isOk=DataLogQueue.add(new DataLog(dbName,dataName, table, rowid, opType, describes, status,opperson));
			if(!isOk){
				logger.error("DataLogQueue add Log falied and queueSize is"+DataLogQueue.size());
			}
	}
	
	/**这是个非阻塞方法，可以放心调用.
	 * @param dbName 数据仓库  --JRK,GXK,JCK...
	 * @param dataName 数据名称  --资源目录名称
	 * @param table 表名
	 * @param condition 数据条件  cloumn1>1 and cloumn2<3
	 * @param opType 操作类型--脱敏脱密，分析，数据接入
	 * @param describes 操作描述--
	 * @param status  默认成功
	 */
	public static void saveLog(String dbName,String dataName,String table,String condition,String idCloumnName,String opType,String describes,String status,String opperson){
		if("".equals(opperson)||opperson==null)
		{
			if(Session.getCurrUser()!=null)
			opperson=Session.getCurrUser().getUsername();
		}
		
		boolean isOk=DataConditionLogQueue.add(new DataConditionLog(dbName,dataName, table, condition, idCloumnName, opType, describes, status,opperson));
		if(!isOk){
			logger.error("DataConditionLogQueue add Log falied and queueSize is"+DataConditionLogQueue.size());
		}
	}
	
	private static void saveDataLog(DataLog log){
		DBSession session=DataBaseUtil.getStatelessHibernateSession("LogDb");
		session.beginTransaction();
		session.save(log);
		session.commit();
		session.close();
	};
	
	private static void saveDataConditionLog(DataConditionLog log){
		DBSession dbsession=DataBaseUtil.getStatelessHibernateSession(log.getDbName());
		SQLQuery query=dbsession.createSQLQuery("select * from "+log.getTable() +" where "+log.getCondition());
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		query.setFirstResult(0);
		query.setMaxResults(1000);
		List datas=query.list();
		int i=0;
		while(datas.size()!=0){
			DBSession LogDbsession=DataBaseUtil.getStatelessHibernateSession("LogDb");
			LogDbsession.beginTransaction();
			for(Object o:datas){
				Map data=(Map)o;
				DataLog dataLog=new DataLog(log.getDbName(), log.getDataName(), log.getTable(), (String)data.get(log.getIdCloumnName().toLowerCase()), log.getOpType(), log.getDescribes(), log.getStatus(),log.getOpperson());
				LogDbsession.save(dataLog);
			}
			LogDbsession.commit();
			LogDbsession.close();
			i++;
			query.setFirstResult(1000*i);
			query.setMaxResults(1000);
			datas=query.list();
		}
		dbsession.close();
		
	};
}
