package com.sunsheen.hkbp.rs.servicecommon;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.contexts.TestLifecycle;

import com.sunsheen.jfids.system.base.composite.dao.IDao;
import com.sunsheen.jfids.system.data.base.IQueryForSingleObject;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.init.SystemInit;
import com.sunsheen.jfids.util.CommonUtil;
public class QueryTxtForCount implements IQueryForSingleObject {
	@Override
	public Object getObject(Map<String, Object> config) {
		System.out.println("config:"+config);
		int lineNum = 0;
		try {
			String sql = QuerySQLUtil.getCountSql(config);
			System.out.println("执行sql:"+sql);
			if (sql != null) {
				TestLifecycle.beginTest(SystemInit.getServletContext(), new HashMap<String, Object>());
				IDao dao = CommonUtil.getServiceFromScaDomain("DaoComponent",IDao.class);
				DBSession session = (DBSession) dao.getSession("JRK");
				Object condition = config.get("condition");
				Object BLURQUERY = config.get("BLURQUERY");
//				if ((condition == null || "".equals(condition)) && (BLURQUERY == null || "".equals(BLURQUERY))) {
//					float a = (float) session.createSQLQuery(sql).uniqueResult();
//					lineNum = (int)a;
//				} else {
				 BigInteger a = (BigInteger) session.createSQLQuery(sql).uniqueResult();
					lineNum = a.intValue();
//				}
				
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		return lineNum;
	}

}
