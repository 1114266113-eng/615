package com.sunsheen.jfids.bigdata.govern.metadata.audit;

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

@Name("com.sunsheen.jfids.bigdata.govern.metadata.audit.MetaAuditManager")
public class MetaAuditManager {

	@WebRemote
	public Map<String, Object> del(List<Map<String, Object>> rules) {
		Map<String, Object> ret = new HashMap<String, Object>();
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		dbSession.beginTransaction();
		for (int i = 0; i < rules.size(); i++) {
			int j = dbSession.createDySQLQuery(
					"MetaDataAudit.metadataAuditDelete", rules.get(i))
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
	public Map<String, Object> putStorage(Map<String, Object> rules) {
		Map<String, Object> ret = new HashMap<String, Object>();
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		dbSession.beginTransaction();
		rules.put("comdataitemid", UUID.randomUUID().toString().replaceAll("-", ""));
		rules.put("created_user_id", Session.getCurrUser().getId());
		rules.put("created_user_name", Session.getCurrUser().getUsername());
		rules.put("creation_date", new Date());
		rules.put("audit_state", "已入库");
		int j = dbSession.createDySQLQuery("Com_Data_Item.comDataItemInsert",
				rules).executeUpdate();
		int i = dbSession.createDySQLQuery("MetaDataAudit.metadataAuditUpdateState2",
				rules).executeUpdate();
		if (j > 0&&i>0) {
			ret.put("code", ReturnT.SUCCESS_CODE);
			ret.put("msg", "入库成功");
			dbSession.commit();
		} else {
			ret.put("code", ReturnT.FAIL_CODE);
			ret.put("msg", "入库失败");
			dbSession.rollback();
		}

		dbSession.close();
		return ret;

	}
}
