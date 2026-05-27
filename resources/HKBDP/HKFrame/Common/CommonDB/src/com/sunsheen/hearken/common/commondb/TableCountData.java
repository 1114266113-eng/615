package com.sunsheen.hearken.common.commondb;



import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.hibernate.SQLQuery;
import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.system.base.composite.data.query.QueryParameterImpl;
import com.sunsheen.jfids.system.data.base.IQueryForSingleObject;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.database.IdsSession;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.util.DataBaseUtil;
import com.sunsheen.jfids.util.IdsDataBaseUtil;


public class TableCountData implements IQueryForSingleObject{
	


	@Override
	public Object getObject(Map<String, Object> arg0) {
		// TODO 自动生成的方法存根
		DBSession session = DataBaseUtil.getHibernateSession();
		
		HashMap<String,Object> paramsMap = new HashMap<String,Object>();
		paramsMap.put("connect_id", arg0.get("connect_id").toString());
		HashMap connectMap = (HashMap) session.createDySQLQuery("ConnectionMgr.getConnMsgById", paramsMap)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		CommonDBUtils util = new CommonDBUtils();
		List<Map<String, Object>> list = null;
		connectMap.putAll(arg0);
		try {
			list = util.getFieldsWithPage(connectMap,0);
		} catch (Exception e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
		}
		System.out.println("c1");
		return list.size();
	}

}
