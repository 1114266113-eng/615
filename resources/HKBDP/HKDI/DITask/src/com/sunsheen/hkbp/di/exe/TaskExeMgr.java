package com.sunsheen.hkbp.di.exe;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.hkbp.xxljob.schedule.api.JobInfoAPI;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbp.di.exe.TaskExeMgr")
public class TaskExeMgr {

	@WebRemote
	public Map<String, Object> addschedule(HashMap<String, Object> jobInfo,HashMap<String, Object> taskdata){
		DBSession session=DataBaseUtil.getHibernateSession();
		String in_sch_id = UUID.randomUUID().toString();
		String sch_config_id = (String) jobInfo.get("jobInfoId");
		String task_config_id = (String) taskdata.get("task_config_id");
		String id = (String) jobInfo.get("jobInfoId");
		String jobGroup = (String) jobInfo.get("jobGroup");
		String jobCron = (String) jobInfo.get("jobCron");
		String jobDesc = (String) jobInfo.get("jobDesc");
		String author = (String) jobInfo.get("author");
		String alarmEmail = (String) jobInfo.get("alarmEmail");
		String executorRouteStrategy = (String) jobInfo.get("executorRouteStrategy");
		String executorHandler = (String) jobInfo.get("executorHandler");
		String executorParam = (String) jobInfo.get("executorParam");
		String executorBlockStrategy = (String) jobInfo.get("executorBlockStrategy");
		String executorFailStrategy = (String) jobInfo.get("executorFailStrategy");
		String glueType = (String) jobInfo.get("glueType");
		String glueSource = (String) jobInfo.get("glueSource");
		String glueRemark = (String) jobInfo.get("glueRemark");
		String childJobKey = (String) jobInfo.get("childJobKey");
		Map<String, Object> jobinfomsg = null;
		
		//开启事务控制
		session.beginTransaction();
		try {
			//将task_config表与调度id关联存储到接入调度关联表
			String in_sch = "INSERT INTO in_sch (in_sch_id,sch_config_id,state,task_config_id) VALUES ('"
					+ in_sch_id+"', '"
					+ sch_config_id+"', '01', '"
					+ task_config_id+"')";
			session.createSQLQuery(in_sch).executeUpdate();
			jobinfomsg = new JobInfoAPI().addschedule(id, jobGroup, jobCron, jobDesc,
					author, alarmEmail, executorRouteStrategy, executorHandler,
					executorParam, executorBlockStrategy, executorFailStrategy,
					glueType, glueSource, glueRemark, childJobKey);
			String jobinfomsgcode = jobinfomsg.get("code").toString();
			if(jobinfomsgcode!="200.0"&&!jobinfomsgcode.equals("200.0")&&
					jobinfomsgcode!="200"&&!jobinfomsgcode.equals("200")){//若添加任务出错了
				session.rollback();
				return jobinfomsg;
			}
			
			session.commit();
			return jobinfomsg;
		} catch (Exception e) {
			session.rollback();
			e.printStackTrace();
			return ReturnMsg.beanToMap(new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage()));
		}finally{
			//session.close();
		}
	}
	@WebRemote
	public Map<String, Object> reschedule(HashMap<String, Object> jobInfo){
		String id = (String) jobInfo.get("id");
		String jobGroup = jobInfo.get("jobGroup").toString();
		String jobCron = (String) jobInfo.get("jobCron");
		String jobDesc = (String) jobInfo.get("jobDesc");
		String author = (String) jobInfo.get("author");
		String alarmEmail = (String) jobInfo.get("alarmEmail");
		String executorRouteStrategy = (String) jobInfo.get("executorRouteStrategy");
		String executorHandler = (String) jobInfo.get("executorHandler");
		String executorParam = (String) jobInfo.get("executorParam");
		String executorBlockStrategy = (String) jobInfo.get("executorBlockStrategy");
		String executorFailStrategy = (String) jobInfo.get("executorFailStrategy");
		String childJobKey = (String) jobInfo.get("childJobKey");
		try {
			return new JobInfoAPI().reschedule(id, jobCron, jobDesc, author, alarmEmail, executorHandler, executorParam, executorBlockStrategy, executorFailStrategy, childJobKey, executorRouteStrategy);
		} catch (Exception e) {
			return (Map<String, Object>) new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage());
		}
	}
	@WebRemote
	public Map<String, Object> resumeschedule(HashMap<String, Object> jobInfo){
		DBSession session=DataBaseUtil.getHibernateSession();		
		String id = (String) jobInfo.get("id");
		//开启事务控制
		session.beginTransaction();
		try {
			//修改接入调度关联表任务状态为执行中
			String update_in_sch = "UPDATE in_sch SET state='01' WHERE (task_config_id='"+jobInfo.get("task_config_id")+"')";
			session.createSQLQuery(update_in_sch).executeUpdate();
			Map<String, Object> jobinfomsg = new JobInfoAPI().resumeschedule(id);
			String jobinfomsgcode = jobinfomsg.get("code").toString();
			if(jobinfomsgcode!="200.0"&&!jobinfomsgcode.equals("200.0")&&
					jobinfomsgcode!="200"&&!jobinfomsgcode.equals("200")){//若添加任务出错了
				session.rollback();
				return jobinfomsg;
			}
			session.commit();
			return jobinfomsg;
		} catch (Exception e) {
			session.rollback();
			e.printStackTrace();
			return (Map<String, Object>) new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage());
		} finally{
			//session.close();
		}
	}
	@WebRemote
	public Map<String, Object> pauseschedule(HashMap<String, Object> jobInfo){
		DBSession session=DataBaseUtil.getHibernateSession();		
		String id = (String) jobInfo.get("id");
		//开启事务控制
		session.beginTransaction();
		try {
			//修改接入调度关联表任务状态为暂停
			String update_in_sch = "UPDATE in_sch SET state='02' WHERE (task_config_id='"+jobInfo.get("task_config_id")+"')";
			session.createSQLQuery(update_in_sch).executeUpdate();
			Map<String, Object> jobinfomsg = new JobInfoAPI().pauseschedule(id);
			String jobinfomsgcode = jobinfomsg.get("code").toString();
			if(jobinfomsgcode!="200.0"&&!jobinfomsgcode.equals("200.0")&&
					jobinfomsgcode!="200"&&!jobinfomsgcode.equals("200")){//若添加任务出错了
				session.rollback();
				return jobinfomsg;
			}
			session.commit();
			return jobinfomsg;
		} catch (Exception e) {
			session.rollback();
			e.printStackTrace();
			return (Map<String, Object>) new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage());
		} finally{
			//session.close();
		}
	}
	@WebRemote
	public Map<String, Object> delschedule(HashMap<String, Object> jobInfo){
		DBSession session=DataBaseUtil.getHibernateSession();		
		String id = (String) jobInfo.get("id");
		//开启事务控制
		session.beginTransaction();
		try {
			//删除接入调度关联表关联信息
			String del_in_sch = "DELETE FROM in_sch WHERE (task_config_id='"+jobInfo.get("task_config_id")+"')";
			session.createSQLQuery(del_in_sch).executeUpdate();
			Map<String, Object> jobinfomsg = new JobInfoAPI().delschedule(id);
			String jobinfomsgcode = jobinfomsg.get("code").toString();
			if(jobinfomsgcode!="200.0"&&!jobinfomsgcode.equals("200.0")&&
					jobinfomsgcode!="200"&&!jobinfomsgcode.equals("200")){//若添加任务出错了
				session.rollback();
				return jobinfomsg;
			}
			session.commit();
			return jobinfomsg;
		} catch (Exception e) {
			session.rollback();
			e.printStackTrace();
			return (Map<String, Object>) new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage());
		} finally{
			//session.close();
		}
	}
	@WebRemote
	public static Map<String, Object> triggerJob(Map<String, Object> jobInfo) {
		String id = (String) jobInfo.get("id");
		try {
			return new JobInfoAPI().triggerJob(id);
		} catch (Exception e) {
			return (Map<String, Object>) new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage());
		}
	}
}
