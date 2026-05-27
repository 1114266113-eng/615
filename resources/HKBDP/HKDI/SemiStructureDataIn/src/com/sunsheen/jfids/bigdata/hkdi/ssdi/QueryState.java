package com.sunsheen.jfids.bigdata.hkdi.ssdi;

import java.util.HashMap;
import java.util.Map;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.jfids.bigdata.hkdi.ssdi.QueryState")
public class QueryState {
	@WebRemote
	public Map<String, Object> getState(HashMap<String, Object> configInfo) {
		DBSession session = DataBaseUtil.getHibernateSession();
		HashMap<String, Object> taskInfoMes = (HashMap<String, Object>) session.createDySQLQuery("SSDIConfigMgrSql.getSSDIConfigById", configInfo)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		return taskInfoMes;
	}
}
