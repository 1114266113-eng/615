package com.sunsheen.hearken.pm.component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.hibernate.Query;
import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.system.data.component.IDataComponent;
import com.sunsheen.jfids.system.data.component.tree.TreeDataComponent;
import com.sunsheen.jfids.system.data.component.tree.TreeInfo;
import com.sunsheen.jfids.system.data.tree.ITreeDataSource;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public abstract class AProcessTreeDataSource implements ITreeDataSource {

	protected TreeInfo treeInfo = new TreeInfo();

	@Override
	public List<IDataComponent> getListData(HttpServletRequest req, Map<String, Object> paramMap) {
		treeInfo.setColumn(Boolean.valueOf("true".equals(paramMap.get("column"))).booleanValue());
		treeInfo.setCheckbox(Boolean.valueOf("true".equals(paramMap.get("checkbox"))).booleanValue());
		treeInfo.setCheckboxService((String) paramMap.get("service"));
		return createListData();
	}

	public List<IDataComponent> createListData() {
		return new ArrayList<IDataComponent>();
	}

	protected TreeDataComponent createTreeDataComponent(String id, Map<String, String> datas, boolean leaf) {
		return createTreeDataComponent(id, datas.get("name"), datas, leaf);
	}

	protected TreeDataComponent createTreeDataComponent(String id, String text, Map<String, String> datas, boolean leaf) {
		TreeDataComponent tdc = new TreeDataComponent();
		tdc.setId(id);
		tdc.setText(text);
		tdc.setExpanded(false);
		tdc.setCheckbox(treeInfo.isCheckbox());
		tdc.setData(datas);
		if (treeInfo.isColumn())
			tdc.setUiProvider("col");
		tdc.setLeaf(leaf);
		return tdc;
	}

	@SuppressWarnings("unchecked")
	protected List<IDataComponent> findOrganizationTreeDatas(HttpServletRequest req, Map<String, Object> paramMap) {
		List<IDataComponent> dsList = createListData();
		DBSession session = DataBaseUtil.getHibernateSession();
		Query query = session.createDySQLQuery("Organization.selectOrganizationByUser", new HashMap<String, Object>());
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		List<Map<String, Object>> orgList = query.list();
		Map<String, List<IDataComponent>> dcChildrenMap = new HashMap<>();
		for (Map<String, Object> orgMap : orgList) {
			String orgId = (String) orgMap.get("id");
			HashMap<String, String> tdcDatas = new HashMap<>();
			tdcDatas.put("id", (String) orgMap.get("id"));
			tdcDatas.put("name", (String) orgMap.get("text"));
			tdcDatas.put("belongto", (String) orgMap.get("belongto"));
			TreeDataComponent tdc = createTreeDataComponent(orgId, tdcDatas, false);
			tdc.setIconCls("app_application_home_png");

			
			List<IDataComponent> dcChildrenList = new ArrayList<IDataComponent>();
			tdc.setChildren(dcChildrenList);
			dcChildrenMap.put(orgId, dcChildrenList);
			if (!dcChildrenMap.containsKey(tdcDatas.get("belongto"))) {
				dsList.add(tdc);
			} else {
				dcChildrenMap.get(tdcDatas.get("belongto")).add(tdc);
			}
		}
		return dsList;
	}
}
