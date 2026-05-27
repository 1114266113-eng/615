package com.sunsheen.jfids.bigdata.hksbt.ds;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class GetData {
	private List<Map<String,Object>> listmap;
	public List<Map<String, Object>> executeSql(String sqlstr){
		try {
			DBSession session = DataBaseUtil.getHibernateSession("JRK");
			listmap=session.createSQLQuery(sqlstr).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		} catch (Exception e) {
			e.printStackTrace();
		}
		return listmap;
	}
}
