package com.sunsheen.hkbdst.hkdts.sqltool;

import java.util.List;
import java.util.Map;


import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.system.base.composite.dao.IDao;
import com.sunsheen.jfids.system.data.base.IQueryForList;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.CommonUtil;

public class QueryTxtForListImpl implements IQueryForList {
	
	@Override
	public List<Map<String, Object>> getDataList(Map<String, Object> config) {
		//分页信息
		System.out.println("数据信息："+config);
		List<Map<String, Object>> dataList = null;
		try {
			String sql ="";
			System.out.println("执行sql:"+sql);
			if (sql != null) {
				IDao dao = CommonUtil.getServiceFromScaDomain("DaoComponent",IDao.class);
				DBSession session = (DBSession) dao.getSession();
				dataList = session.createSQLQuery("select * from com_data_item limit 0,10").setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		return dataList;
	}
	
}
