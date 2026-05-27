package com.sunsheen.hearken.pm.component;

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.hibernate.Query;
import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.system.data.component.IDataComponent;
import com.sunsheen.jfids.system.data.component.tree.TreeDataComponent;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.util.DataBaseUtil;

public class DHProcessDataSource extends AProcessTreeDataSource {
	@SuppressWarnings("unchecked")
	@Override
	public List<IDataComponent> getListData(HttpServletRequest req, Map<String, Object> paramMap) {
		DBSession session = DataBaseUtil.getHibernateSession();
		HashMap<String, Object> params = new HashMap<String, Object>();
		params.put("organizationId", Session.getCurrUser().getDepart().get(0).getId());
		params.put("name", paramMap.get("name"));
		params.put("uniquekey", paramMap.get("uniquekey"));
		params.put("orgName", paramMap.get("orgName"));
		params.put("creator", paramMap.get("creator"));
		params.put("type", paramMap.get("type"));
		System.out.println("===========================" + paramMap);
		Query query = session.createDySQLQuery("Process.selectByOrganization", params);
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		List<Map<String, Object>> processList = query.list();
		List<IDataComponent> dsList = super.getListData(req, paramMap);
		String type = "access_datahandle";
		if(paramMap.get("type") != null){
			type = paramMap.get("type").toString();
		}
		for (Map<String, Object> processMap : processList) {
			if (((String) processMap.get("type")).contains(type)) {
				String id = (String) processMap.get("id");
				HashMap<String, String> tdcDatas = new HashMap<>();
				tdcDatas.put("id", (String) id);
				tdcDatas.put("name", (String) processMap.get("name"));
				tdcDatas.put("version", processMap.get("version").toString());
				tdcDatas.put("content", processMap.get("content").toString());
				tdcDatas.put("uniquekey", (String) processMap.get("uniquekey"));
				Timestamp date = (Timestamp) processMap.get("createtime");
				if (date != null)
					tdcDatas.put("date", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date));
				tdcDatas.put("creator", (String) processMap.get("creator"));
				tdcDatas.put("type", (String) processMap.get("type"));
				tdcDatas.put("orgname", (String) processMap.get("orgname"));
				if(type.equals("synchronization")){
					params.put("id", id);
					Query querySynch = session.createDySQLQuery("DataHandle.inSynchProcessSelect", params);
					if(querySynch.list().size() == 1){
						tdcDatas.put("status", "默认");
					}else{
						tdcDatas.put("status", " ");
					}
				}
				TreeDataComponent tdc = createTreeDataComponent(id, tdcDatas, true);
				tdc.setIconCls("app_fatcow_211_png");
				dsList.add(tdc);
			}
		}
		session.close();
		return dsList;
	}
}
