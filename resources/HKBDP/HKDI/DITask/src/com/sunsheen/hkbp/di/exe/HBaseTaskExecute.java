package com.sunsheen.hkbp.di.exe;

import java.util.HashMap;
import java.util.Map;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
@Name("com.sunsheen.hkbp.di.exe.HBaseTaskExecute")
public class HBaseTaskExecute {
	
	@WebRemote
	public void execute(HashMap<String,Object> configInfo) {
		//首先根据id获取配置信息
		DBSession session = DataBaseUtil.getHibernateSession();
		HashMap<String,Object> taskInfoMes = (HashMap<String, Object>) session.createDySQLQuery("SSDIConfigMgrSql.getSSDIConfigById",configInfo).
					setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		DBSession session1 = DataBaseUtil.getHibernateSession();
		taskInfoMes.put("state0", "1");
		session1.createDySQLQuery("SSDIConfigMgrSql.updateState", taskInfoMes).executeUpdate();
		session.beginTransaction();
		try{
			if(taskInfoMes.get("inway").equals("xml")||"xml"==taskInfoMes.get("inway")){
				XmlFileDataIn xmlFileDataIn = new XmlFileDataIn();
				xmlFileDataIn.doDataIn(taskInfoMes,session);
			}else if(taskInfoMes.get("inway").equals("mongodb")||"mongodb"==taskInfoMes.get("inway")){
				//查询数据库连接信息
				Map tempMap = new HashMap();
				tempMap.put("connect_id", taskInfoMes.get("connectionid"));
				HashMap<String,Object> mongodbConfig = (HashMap<String, Object>) session.createDySQLQuery("ConnectionMgr.getConnMsgById",tempMap).
						setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
				MongoDBDataIn mongoDBDataIn = new MongoDBDataIn();
				Thread.currentThread().sleep(10000);
				mongoDBDataIn.doDataIn(taskInfoMes,mongodbConfig, session);
			} else if(taskInfoMes.get("inway").equals("html")) {
				HtmlFileDataIn htmlFileDataIn = new HtmlFileDataIn();
				htmlFileDataIn.doDataIn(taskInfoMes, session);
			}
			session.commit();
		}catch(Exception e){
			session.rollback();
			e.printStackTrace();
		}finally{
			taskInfoMes.put("state0", "0");
			session1.createDySQLQuery("SSDIConfigMgrSql.updateState", taskInfoMes).executeUpdate();
			session1.close();
			session.close();
		}
	}

}
