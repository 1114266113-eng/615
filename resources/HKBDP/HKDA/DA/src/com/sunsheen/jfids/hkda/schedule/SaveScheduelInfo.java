package com.sunsheen.jfids.hkda.schedule;

import java.util.Map;

import org.hibernate.dialect.JDataStoreDialect;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hkbp.xxljob.schedule.api.JobInfoAPI;

@Name("com.sunsheen.jfids.hkda.schedule.SaveScheduelInfo")
public class SaveScheduelInfo {
	@WebRemote
	public Map<String,Object> insertOrUpdateScheduleInfo(Map<String,Object> map){
		Map<String, Object> retMap=null;
		if(map.get("type").equals("insert")){
			JobInfoAPI jfa=new JobInfoAPI();
			try {
				retMap=jfa.addschedule(map.get("jobInfoId").toString(), map.get("jobGroup").toString(), 
						map.get("jobCron").toString().trim(), map.get("jobDesc").toString(), map.get("author").toString(),
						map.get("alarmEmail").toString(), map.get("executorRouteStrategy").toString(), 
						map.get("executorHandler").toString(),map.get("executorParam").toString(), 
						map.get("executorBlockStrategy").toString(), map.get("executorFailStrategy").toString(),
						map.get("glueType").toString(),"", "", map.get("childJobKey").toString());
			} catch (Exception e) {
				e.printStackTrace();
			}
		}else if(map.get("type").equals("update")){
			JobInfoAPI jfa=new JobInfoAPI();
			try {
				retMap=jfa.reschedule(map.get("jobInfoId").toString(), map.get("jobCron").toString().trim(), 
						map.get("jobDesc").toString(), map.get("author").toString(), 
						map.get("alarmEmail").toString(), map.get("executorHandler").toString(), 
						map.get("executorParam").toString(), map.get("executorBlockStrategy").toString(), 
						map.get("executorFailStrategy").toString(), map.get("childJobKey").toString(), 
						map.get("executorRouteStrategy").toString());
			} catch (Exception e) {
				e.printStackTrace();
			}
		}else{
			
		}
		return retMap;
	}
	@WebRemote
	public Map<String,Object> changeScheduelSatus(Map<String,Object> map){
		JobInfoAPI jfa=new JobInfoAPI();
		Map<String, Object> retMap=null;
		if(map.get("status").equals("启用中")){
			try {
				retMap=jfa.pauseschedule(map.get("jobInfoId").toString());
			} catch (Exception e) {
				e.printStackTrace();
			}
		}else if(map.get("status").equals("暂停中")){
			try {
				retMap=jfa.resumeschedule(map.get("jobInfoId").toString());
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
		return retMap;
	}
	@WebRemote
	public Map<String,Object> delScheduelInfo(Map<String,Object> map){
		JobInfoAPI jfa=new JobInfoAPI();
		Map<String, Object> retMap=null;
		if(!(map.get("jobInfoId").equals("")&&map.get("jobInfoId")!=null)){
			try {
				retMap=jfa.delschedule(map.get("jobInfoId").toString());
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
		return retMap;
	}
}
