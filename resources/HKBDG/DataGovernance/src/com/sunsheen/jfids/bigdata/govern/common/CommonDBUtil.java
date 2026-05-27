package com.sunsheen.jfids.bigdata.govern.common;

import java.util.HashMap;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.jfids.bigdata.govern.common.CommonDBUtil")
public class CommonDBUtil {
	
	@WebRemote
	public HashMap<String, Object> getValues(HashMap<String, Object> formData) throws Exception {
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		HashMap<String, Object> dbData = (HashMap<String, Object>) dbSession
				.createDySQLQuery((String)formData.get("sqlid"),
						formData)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.uniqueResult();
		return dbData;
		
	}
}
