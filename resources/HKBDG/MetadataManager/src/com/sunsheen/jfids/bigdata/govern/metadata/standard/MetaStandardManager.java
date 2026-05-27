package com.sunsheen.jfids.bigdata.govern.metadata.standard;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hkbp.xxljob.jobhandler.MetaDataAcquisitionJobHandler;
import com.sunsheen.hkbp.xxljob.schedule.api.JobInfoAPI;
import com.sunsheen.jfids.bigdata.common.message.ReturnT;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.jfids.bigdata.govern.metadata.standard.MetaStandardManager")
public class MetaStandardManager {
	@WebRemote
	public Map<String, Object> add(Map<String, Object> rules) {
		Map<String, Object> ret = new HashMap<String, Object>();
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		String metadata_standard_id = UUID.randomUUID().toString();
		rules.put("metadata_standard_id", metadata_standard_id);
		rules.put("create_time", new Date());
		rules.put("update_time", new Date());
		rules.put("creator", Session.getCurrUser().getUsername());
		rules.put("state", "20");
		dbSession.beginTransaction();
		try {
			int i = dbSession.createDySQLQuery(
					"MetaStandard.metadataStandardInsert", rules)
					.executeUpdate();
			if (i > 0) {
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
		} finally {
			dbSession.close();
		}
		return ret;
	}

	@WebRemote
	public Map<String, Object> update(Map<String, Object> rules) {
		Map<String, Object> ret = new HashMap<String, Object>();
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		rules.put("update_time", new Date());
		dbSession.beginTransaction();
		try {
			int i = dbSession.createDySQLQuery(
					"MetaStandard.metadataStandardUpdate", rules)
					.executeUpdate();
			if (i > 0) {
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
					"MetaStandard.metadataStandardDelete", rules.get(i))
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
		return ret;

	}

	@WebRemote
	public Map<String, Object> execute(Map<String, Object> rules) {
		Map<String, Object> ret = new HashMap<String, Object>();
		String metadata_acquisition_id = (String) rules
				.get("metadata_acquisition_id");
		String str[] = { metadata_acquisition_id };
		try {
			com.xxl.job.core.biz.model.ReturnT<String> ret1 = new MetaDataAcquisitionJobHandler()
					.execute(str);
			if (ret1.getCode() == 200) {
				ret.put("code", ReturnT.SUCCESS_CODE);
				ret.put("msg", "删除成功");
			} else {
				ret.put("code", ReturnT.FAIL_CODE);
				ret.put("msg", "删除失败");
			}
		} catch (Exception e) {
			ret.put("code", ReturnT.FAIL_CODE);
			ret.put("msg", e.getMessage());
			e.printStackTrace();
		}

		return ret;

	}

	@WebRemote
	public Map<String, Object> startAndStop(Map<String, Object> rules) {
		Map<String, Object> ret = new HashMap<String, Object>();
		String state = (String) rules.get("state");
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		dbSession.beginTransaction();
		
		
		try {
			int i = 0;
			if("20".equals(state)){
				rules.put("state", "21");
				i = dbSession.createDySQLQuery(
						"MetaStandard.startAndStop", rules)
						.executeUpdate();
			}else if("21".equals(state)) {
				rules.put("state", "20");
				i = dbSession.createDySQLQuery(
						"MetaStandard.startAndStop", rules)
						.executeUpdate();
			}
			
			if (i > 0) {
				ret.put("code", ReturnT.SUCCESS_CODE);
				ret.put("msg", "启停成功");
				dbSession.commit();
			} else {
				ret.put("code", ReturnT.FAIL_CODE);
				ret.put("msg", "启停失败");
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
	public Map<String, Object> qualityAssessment(Map<String, Object> rules) {
		Map<String, Object> ret = new HashMap<String, Object>();
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		List<Map> list = dbSession.createDySQLQuery("MetaStandard.metadataStandardSelect", ret).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		new StandardQA().handleList(list, 1, ret);
		return ret;
	}
}
