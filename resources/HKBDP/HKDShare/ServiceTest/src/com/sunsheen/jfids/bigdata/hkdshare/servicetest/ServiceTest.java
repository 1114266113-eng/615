package com.sunsheen.jfids.bigdata.hkdshare.servicetest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.jfids.bigdata.hkdshare.servicetest.ServiceTest")
public class ServiceTest {
	@WebRemote
	public static Map<String, Object> getNameItem(HashMap<String, Object> map){
		DBSession session=DataBaseUtil.getHibernateSession();
		Map<String, Object> retMsg = new HashMap<String, Object>();
		String cid = map.get("cid").toString();
		String Jsons2 = map.get("Jsons2").toString();
		//判断模式
		session.beginTransaction();
		String sql = "select GROUP_CONCAT(name_item) as name_item from com_class_item_rel where rescataid=(select comrescatalogid from com_rescatalog where rescataen='"+
				cid+"')and name_en in ("+Jsons2+")";
		List<Map<String,Object>> allList = (List<Map<String,Object>>)session.createSQLQuery(sql).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		
		return allList.get(0);
	}
}
