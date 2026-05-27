package com.sunsheen.jfids.bigdata.hkdi.ssdi;

import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hkbp.xxljob.schedule.api.JobInfoAPI;

/**
 * 半结构化数据采集-mongo数据采集定时任务配置
 * @author 51052
 *
 */
@Name("com.sunsheen.jfids.bigdata.hkdi.ssdi.ScheTaskConfig")
public class ScheTaskConfig {
	/**
	 * 新增定时任务
	 * @param map
	 * @return
	 */
	@WebRemote
	public Map<String,Object> addSSSchedule(Map<String,Object> map){
		Map<String, Object> retMap=null;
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
		return retMap;
	}
	
	/**
	 * 修改定时任务
	 * @param map
	 * @return
	 */
	@WebRemote
	public Map<String,Object> updateSSSchedule(Map<String,Object> map){
		Map<String, Object> retMap=null;
			JobInfoAPI jfa=new JobInfoAPI();
			try {
				retMap=jfa.reschedule(map.get("id").toString(), map.get("jobCron").toString().trim(), 
						map.get("jobDesc").toString(), map.get("author").toString(), 
						map.get("alarmEmail").toString(), map.get("executorHandler").toString(), 
						map.get("executorParam").toString(), map.get("executorBlockStrategy").toString(), 
						map.get("executorFailStrategy").toString(), map.get("childJobKey").toString(), 
						map.get("executorRouteStrategy").toString());
			} catch (Exception e) {
				e.printStackTrace();
			}
		return retMap;
	}
	
	/**
	 * 删除定时任务
	 * @param map
	 * @return
	 */
	@WebRemote
	public Map<String,Object> delSSSchedule(Map<String,Object> map){
		Map<String, Object> retMap=null;
			JobInfoAPI jfa=new JobInfoAPI();
			try {
				retMap = jfa.delschedule(map.get("sch_id").toString());
			} catch (Exception e) {
				e.printStackTrace();
			}
		return retMap;
	}
	
	/**
	 * 立即执行任务
	 * @param map
	 * @return
	 */
	@WebRemote
	public Map<String,Object> triggerSSSchedule(Map<String,Object> map){
		Map<String, Object> retMap=null;
			JobInfoAPI jfa=new JobInfoAPI();
			try {
				retMap = jfa.triggerJob(map.get("sch_id").toString());
			} catch (Exception e) {
				e.printStackTrace();
			}
		return retMap;
	}
	
	/**
	 * 暂停调度任务
	 * @param map
	 * @return
	 */
	@WebRemote
	public Map<String,Object> pauseSSSchedule(Map<String,Object> map){
		Map<String, Object> retMap=null;
			JobInfoAPI jfa=new JobInfoAPI();
			try {
				retMap = jfa.pauseschedule(map.get("sch_id").toString());
			} catch (Exception e) {
				e.printStackTrace();
			}
		return retMap;
	}
	
	/**
	 * 恢复调度任务
	 * @param map
	 * @return
	 */
	@WebRemote
	public Map<String,Object> resumeSSSchedule(Map<String,Object> map){
		Map<String, Object> retMap=null;
			JobInfoAPI jfa=new JobInfoAPI();
			try {
				retMap = jfa.resumeschedule(map.get("sch_id").toString());
			} catch (Exception e) {
				e.printStackTrace();
			}
		return retMap;
	}
}
