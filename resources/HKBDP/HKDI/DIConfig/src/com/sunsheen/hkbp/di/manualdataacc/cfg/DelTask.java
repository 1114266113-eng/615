package com.sunsheen.hkbp.di.manualdataacc.cfg;

import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbp.di.manualdataacc.cfg.DelTask")
public class DelTask {
	@WebRemote
	public Map<String,Object> delTaskRelevant(Map<String,Object> map){
		Map<String,Object> retMap=new HashMap<String, Object>();
		DBSession session=DataBaseUtil.getHibernateSession();
		try {
			session.beginTransaction();
			session.createSQLQuery("delete from in_sda_config where configid='"+map.get("inconfigid").toString()+"'").executeUpdate();
			session.createSQLQuery("delete from in_task_config where intaskconfigid='"+map.get("intaskconfigid").toString()+"'").executeUpdate();
			session.createSQLQuery("delete from in_db_config_fieldmapping where db_config_id='"+map.get("intaskconfigid").toString()+"'").executeUpdate();
			session.commit();
			retMap.put("retCode", 1);
			retMap.put("retMes", "删除成功！");
			return retMap;
		} catch (Exception e) {
			session.rollback();
			e.printStackTrace();
			retMap.put("retCode", 0);
			retMap.put("retMes", "删除失败！");
			return retMap;
		}
	}
}
