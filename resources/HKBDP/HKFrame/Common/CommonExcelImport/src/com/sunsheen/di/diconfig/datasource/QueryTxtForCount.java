package com.sunsheen.di.diconfig.datasource;

import java.math.BigInteger;
import java.util.Map;

import com.sunsheen.jfids.system.base.composite.dao.IDao;
import com.sunsheen.jfids.system.data.base.IQueryForSingleObject;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.CommonUtil;
public class QueryTxtForCount implements IQueryForSingleObject {
	@Override
	public Object getObject(Map<String, Object> config) {
		int lineNum = 0;
		try {
			String sql = QuerySQLUtil.getCountSql(config);
			System.out.println("执行sql:"+sql);
			if (sql != null) {
				IDao dao = CommonUtil.getServiceFromScaDomain("DaoComponent",IDao.class);
				DBSession session = (DBSession) dao.getSession();
				BigInteger b = (BigInteger) session.createSQLQuery(sql).uniqueResult();
				lineNum = b.intValue();
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		return lineNum;
	}

}
