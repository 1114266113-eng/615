package com.sunsheen.jfids.bigdata.govern.metadata.acquisition;

import java.io.IOException;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.config.ReadConfig;
import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.hkbp.common.net.http.HttpUtils;
import com.sunsheen.hkbp.xxljob.jobhandler.MetaDataAcquisitionJobHandler;
import com.sunsheen.hkbp.xxljob.schedule.api.JobInfoAPI;
import com.sunsheen.hkbp.xxljob.schedule.api.ScheduleUtils;
import com.sunsheen.jfids.bigdata.common.message.ReturnT;
import com.sunsheen.jfids.bigdata.govern.metadata.standard.StandardQA;
import com.sunsheen.jfids.gson.Gson;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.jfids.bigdata.govern.metadata.acquisition.MetaAcquisitionManager")
public class MetaAcquisitionManager {
	@WebRemote
	public Map<String, Object> add(Map<String, Object> rules) {
		Map<String, Object> ret = new HashMap<String, Object>();
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		String scheduler_info_id = UUID.randomUUID().toString();
		String metadata_acquisition_id = UUID.randomUUID().toString();
		rules.put("metadata_acquisition_id", metadata_acquisition_id);
		
		// 不进行质检
		rules.put("metadata_is_qa", "N");
		
		if ("auto".equals(rules.get("task_type"))) {
			rules.put("metadata_acquisitio_state", "01");
			rules.put("scheduler_info_id", scheduler_info_id);
		}else {
			rules.put("scheduler_info_id", "");
			rules.put("metadata_acquisitio_state", "00");
		}
		rules.put("create_time", new Date());
		rules.put("update_time", new Date());
		if(rules.get("file_path")!=null&&!"".equals(rules.get("file_path"))){
			rules.put("file_path", ReadConfig.getConfig("FileUpload.path")+rules.get("file_path"));
		}
		rules.put("creator", Session.getCurrUser().getUsername());
		dbSession.beginTransaction();
		try {
			int i = dbSession.createDySQLQuery(
					"MetaAcquisition.metadataAcquisitionInsert", rules)
					.executeUpdate();
			if (i > 0) {
				if ("auto".equals(rules.get("task_type"))) {
					rules.put("metadata_acquisitio_state", "01");
					String id = (String) rules.get("scheduler_info_id");
					String jobGroup;
					if (rules.get("jobGroup") instanceof String) {
						jobGroup = (String) rules.get("jobGroup");
					} else {
						jobGroup = String.valueOf(((Double) rules
								.get("jobGroup")).intValue());
					}
					String jobCron = (String) rules.get("jobCron");
					String jobDesc;
					if ("".equals(rules.get("comment"))
							|| rules.get("comment") == null) {
						jobDesc = "无";
					} else {
						jobDesc = (String) rules.get("comment");
					}
					String author = Session.getCurrUser().getUsername();
					String alarmEmail = (String) rules.get("alarmEmail");
					String executorRouteStrategy = "LEAST_RECENTLY_USED";
					String executorBlockStrategy = "DISCARD_LATER";
					String executorFailStrategy = "FAIL_ALARM";
					String executorParam = rules.get("connect_id")+","+metadata_acquisition_id;
					String childJobKey = "";
					String executorHandler = "MetaDataAcquisitionJobHandler";
					String glueType = "BEAN";
					String glueRemark = "";
					String glueSource = "";
					try {
						Map<String, Object> map = new JobInfoAPI().addschedule(
								id, jobGroup, jobCron, jobDesc, author,
								alarmEmail, executorRouteStrategy,
								executorHandler, executorParam,
								executorBlockStrategy, executorFailStrategy,
								glueType, glueSource, glueRemark, childJobKey);
						if (((Double) map.get("code")).intValue() == 200) {
							ret.put("code", ReturnT.SUCCESS_CODE);
							ret.put("msg", "添加成功");
							dbSession.commit();
						} else {
							ret.put("code", ReturnT.FAIL_CODE);
							ret.put("msg", "添加失败");
							dbSession.rollback();
						}
					} catch (Exception e) {
						ret.put("code", ReturnT.FAIL_CODE);
						ret.put("msg", e.getMessage());
						dbSession.rollback();
						e.printStackTrace();
					}
				} else {
					ret.put("code", ReturnT.SUCCESS_CODE);
					ret.put("msg", "添加成功");
					dbSession.commit();
				}
			} else {
				ret.put("code", ReturnT.FAIL_CODE);
				ret.put("msg", "添加失败");
				dbSession.rollback();
			}
		} catch (Exception e) {
			ret.put("code", ReturnT.FAIL_CODE);
			ret.put("msg", e.getMessage());
			dbSession.rollback();
			e.printStackTrace();
		} finally {
			dbSession.close();
		}
		return ret;
	}

	@WebRemote
	public Map<String, Object> update(Map<String, Object> rules) {
		Map<String, Object> ret = new HashMap<String, Object>();
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();	
		String scheduler_info_id = UUID.randomUUID().toString();
		if ("auto".equals(rules.get("task_type"))) {
			rules.put("", "01");
			if(rules.get("scheduler_info_id")==null&&"".equals(rules.get("scheduler_info_id"))){
				rules.put("scheduler_info_id", scheduler_info_id);
			}
			rules.put("metadata_acquisitio_state", "01");
		}else {
			rules.put("scheduler_info_id", "");
			rules.put("metadata_acquisitio_state", "00");
		}
		rules.put("update_time", new Date());
		if(rules.get("file_path")!=null&&!"".equals(rules.get("file_path"))){
			rules.put("file_path", ReadConfig.getConfig("FileUpload.path")+rules.get("file_path"));
		}
		dbSession.beginTransaction();
		try {
			int i = dbSession.createDySQLQuery(
					"MetaAcquisition.metadataAcquisitionUpdate", rules)
					.executeUpdate();
			if (i > 0) {
				if ("auto".equals(rules.get("task_type"))) {
					rules.put("metadata_acquisitio_state", "01");
					String id = (String) rules.get("scheduler_info_id");
					String jobGroup;
					if (rules.get("jobGroup") instanceof String) {
						jobGroup = (String) rules.get("jobGroup");
					} else {
						jobGroup = String.valueOf(((Double) rules
								.get("jobGroup")).intValue());
					}
					String jobCron = (String) rules.get("jobCron");
					String jobDesc;
					if ("".equals(rules.get("comment"))
							|| rules.get("comment") == null) {
						jobDesc = "无";
					} else {
						jobDesc = (String) rules.get("comment");
					}
					String author = Session.getCurrUser().getUsername();
					String alarmEmail = (String) rules.get("alarmEmail");
					String executorRouteStrategy = "LEAST_RECENTLY_USED";
					String executorBlockStrategy = "DISCARD_LATER";
					String executorFailStrategy = "FAIL_ALARM";
					String executorParam = rules.get("connect_id")+","+rules.get("metadata_acquisition_id");
					String childJobKey = "";
					String executorHandler = "MetaDataAcquisitionJobHandler";
					String glueType = "BEAN";
					String glueRemark = "";
					String glueSource = "";
					try {
						Map<String, Object> map = new JobInfoAPI().reschedule(id,
								jobCron, jobDesc, author, alarmEmail, executorHandler,
								executorParam, executorBlockStrategy,
								executorFailStrategy, childJobKey,
								executorRouteStrategy);
						if (((Double) map.get("code")).intValue() == 200) {
							ret.put("code", ReturnT.SUCCESS_CODE);
							ret.put("msg", "修改成功");
							dbSession.commit();
						} else {
							ret.put("code", ReturnT.FAIL_CODE);
							ret.put("msg", "修改失败");
							dbSession.rollback();
						}
					} catch (Exception e) {
						ret.put("code", ReturnT.FAIL_CODE);
						ret.put("msg", e.getMessage());
						dbSession.rollback();
						e.printStackTrace();
					}
				} else {
					ret.put("code", ReturnT.SUCCESS_CODE);
					ret.put("msg", "修改成功");
					dbSession.commit();
				}
			} else {
				ret.put("code", ReturnT.FAIL_CODE);
				ret.put("msg", "修改失败");
				dbSession.rollback();
			}
		} catch (Exception e) {
			ret.put("code", ReturnT.FAIL_CODE);
			ret.put("msg", e.getMessage());
			dbSession.rollback();
			e.printStackTrace();
		} finally {
			dbSession.close();
		}
		return ret;

	}

	@WebRemote
	public Map<String, Object> del(List<Map<String, Object>> rules) {
		Map<String, Object> ret = new HashMap<String, Object>();
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		dbSession.beginTransaction();
		for (int i = 0; i < rules.size(); i++) {
			int j = dbSession.createDySQLQuery(
					"MetaAcquisition.metadataAcquisitionDelete", rules.get(i))
					.executeUpdate();
			if (j > 0) {
				ret.put("code", ReturnT.SUCCESS_CODE);
				ret.put("msg", "删除成功");
				dbSession.commit();
			} else {
				ret.put("code", ReturnT.FAIL_CODE);
				ret.put("msg", "删除失败");
				dbSession.rollback();
			}

		}
		dbSession.close();
		return ret;

	}

	@WebRemote
	public Map<String, Object> execute(Map<String, Object> rules) {
		Map<String, Object> ret = new HashMap<String, Object>();
		if(rules.get("scheduler_info_id")!=null&&!"".equals(rules.get("scheduler_info_id"))){
			Map<String, Object> jobinfo = new HashMap<String, Object>();
			jobinfo.put("id", rules.get("scheduler_info_id"));
			String retStr;
			try {
				retStr = HttpUtils
						.post(ScheduleUtils.getUrl(
								ReadConfig.getConfig("ScheduleCenter.JobInfo"),
								ReadConfig.getConfig("ScheduleCenter.JobInfoTrigger")),
								jobinfo);
				if (retStr.indexOf("200")>=0) {
					ret.put("code", ReturnT.SUCCESS_CODE);
					ret.put("msg", "执行成功");
				}else {
					return new Gson().fromJson(retStr, Map.class);
				}
			} catch (IOException e) {
				ret.put("code", ReturnT.FAIL_CODE);
				ret.put("msg", e.getMessage());
				e.printStackTrace();
			}
			
		}else {
			String metadata_acquisition_id = (String) rules
					.get("metadata_acquisition_id");
			String connect_id = (String) rules
					.get("connect_id");
			String str[] = { connect_id,metadata_acquisition_id };
			try {
				com.xxl.job.core.biz.model.ReturnT<String> ret1 = new MetaDataAcquisitionJobHandler().execute(str);
				if (ret1.getCode() == 200) {
					ret.put("code", ReturnT.SUCCESS_CODE);
					ret.put("msg", "任务执行成功");
				} else {
					ret.put("code", ReturnT.FAIL_CODE);
					ret.put("msg", "任务执行失败");
				}
			} catch (Exception e) {
				ret.put("code", ReturnT.FAIL_CODE);
				ret.put("msg", e.getMessage());
				e.printStackTrace();
			}
		}
		return ret;

	}
	
	@WebRemote
	public static Map<String, Object> pauseschedule(
			Map<String, Object> jobInfo) {
		Map<String, Object> ret = new HashMap<String, Object>();
		String id = (String) jobInfo.get("scheduler_info_id");
		jobInfo.put("metadata_acquisitio_state", "02");
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		dbSession.beginTransaction();
		int j = dbSession.createDySQLQuery(
				"MetaAcquisition.metadataAcquisitionUpdateState", jobInfo)
				.executeUpdate();
		if (j > 0) {
			try {
				ret = new JobInfoAPI().pauseschedule(id);
				
			} catch (Exception e) {
				dbSession.rollback();
				return (Map<String, Object>) new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage());
			}
		} else {
			dbSession.rollback();
		}
		dbSession.commit();
		dbSession.close();
		return ret;
		
	}

	@SuppressWarnings("unchecked")
	@WebRemote
	public static Map<String, Object> resumeschedule(
			Map<String, Object> jobInfo) {
		Map<String, Object> ret = new HashMap<String, Object>();
		String id = (String) jobInfo.get("scheduler_info_id");
		jobInfo.put("metadata_acquisitio_state", "01");
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		dbSession.beginTransaction();
		int j = dbSession.createDySQLQuery(
				"MetaAcquisition.metadataAcquisitionUpdateState", jobInfo)
				.executeUpdate();
		if (j > 0) {
			try {
				ret =  new JobInfoAPI().resumeschedule(id);
			} catch (Exception e) {
				dbSession.rollback();
				return (Map<String, Object>) new ReturnMsg(ReturnMsg.FAIL_CODE, e.getMessage());
			}
		} else {
			dbSession.rollback();
		}
		dbSession.commit();
		dbSession.close();
		return ret;
	}
	
	@WebRemote
	public Map<String, Object> qualityAssessment(Map<String, Object> meta) {
		Map<String, Object> ret = new HashMap<String, Object>();
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		try {
			
			meta.put("state", "20");
			List<Map> list = dbSession.createDySQLQuery("MetaStandard.metadataStandardSelect", meta).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			new StandardQA().handleList(list, 5, meta);
			ret.put("code", ReturnT.SUCCESS_CODE);
			ret.put("msg", "正在质检，请稍后刷新");
		} catch (Exception e) {
			ret.put("code", ReturnT.FAIL_CODE);
			ret.put("msg", "质检失败"+e.getMessage());
			e.printStackTrace();
		} finally{
			dbSession.close();
		}
		return ret;

	}
}
