package com.sunsheen.jfids.bigdata.datahandler;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
@Name("com.sunsheen.jfids.bigdata.datahandler.DataHandlerMgr")
public class DataHandlerMgr {
	
	public void insertDHConfig(String flowId,String typeId,String flowName,String version) throws Exception{
		//将关联插入dh_sch表
		DBSession session=DataBaseUtil.getHibernateSession();
		Map param = new HashMap();
		param.put("dh_sch_id", UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32));
		param.put("flow_config_id", flowId);
		param.put("flowtypeid", typeId);
		param.put("flow_config_name", flowName);
		param.put("version", version);
		session.beginTransaction();
		try{
			session.createDySQLQuery("Pm_process_definition.insertDHSCH", param).executeUpdate();
			session.commit();
		}catch(Exception e){
			session.rollback();
			throw new Exception(e);	
		}
	}
	
	@WebRemote
	public Map<String,Object> delDHConfig(HashMap<String, Object> map){
		//删除关联表中的数据
		DBSession session=DataBaseUtil.getHibernateSession();
		Map<String, Object> retMsg = new HashMap<String, Object>();
		retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
		retMsg.put("retmsg", "保存成功！");
		Map param = new HashMap();
		param.put("id", map.get("flow_config_id"));
		session.beginTransaction();
		try{
			session.createDySQLQuery("Pm_process_definition.delDHSCHByPM", param).executeUpdate();
			session.commit();
		}catch(Exception e){
			session.rollback();
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "保存失败！"+e.getMessage());
		}
		return retMsg;
	}
}
