package com.sunsheen.hkbp.rs.resource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.transform.Transformers;
import org.jboss.seam.ScopeType;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.Scope;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.logic.utils.CommonUtils;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbp.rs.resource.SaveTypeRel")
@Scope(ScopeType.SESSION)
public class SaveTypeRel {
	DBSession session = DataBaseUtil.getHibernateSession();

	/**
	 * 向资料集与资源目录关联表中插入关联信息。
	 * 
	 * @param list1
	 *            构件需要
	 * @param list2
	 *            构件需要
	 * @param hashMap
	 *            资料集和资源目录信息
	 * @return 有提示信息的Map
	 */
	@WebRemote
	public Map<String, Object> save(List list1, List list2,
			HashMap<String, Object> hashMap) {
		Map<String, Object> retMap = new HashMap<String, Object>();
		HashMap json1 = (HashMap) hashMap.get("json1");
		HashMap parjson = (HashMap) hashMap.get("parjson");
		String valid = Validateform(json1, parjson);
		if (!"SUCCESS".equals(valid)) {// 表单验证不通过
			retMap.put("retcode", "2");
			retMap.put("retmsg", valid);
			return retMap;
		}
		List<Map<String, Object>> list = (List<Map<String, Object>>) hashMap
				.get("gridDatas");
		String rescataid = (String) hashMap.get("id");// 资料集id
		String rescataname = (String) hashMap.get("rescataname");// 资料集的名称
		String insertSql = "insert into com_cata_type_rel_record(rescatatypeid,rescataid,rescataname,roottype) values(?,?,?,?)";
		try {
			for (Map<String, Object> map : list) {
				if (map.get("mode") != null && !"".equals(map.get("mode"))
						&& "insert".equals(map.get("mode"))) {
					session.createSQLQuery(insertSql)
							.setString(0, "" + map.get("id"))
							.setString(1, rescataid).setString(2, rescataname)
							.setString(3, "" + map.get("rootcode"))
							.executeUpdate();
				}
			}
		} catch (Exception e) {
			retMap.put("retcode", CommonUtils.FAILURE);
			retMap.put("retmsg", "操作失败！");
			e.printStackTrace();
			return retMap;
		}
		retMap.put("retcode", CommonUtils.SUCCESS);
		retMap.put("retmsg", "操作成功！");
		return retMap;
	}

	private String Validateform(HashMap json1, HashMap parjson) {
		HashMap<String, Object> ret1 = (HashMap<String, Object>) session
				.createDySQLQuery(
						"ComRescatalogRecord.queryRescatacodeByCodeAndId",
						json1)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.uniqueResult();
		System.out.println("===="+parjson.get("flag"));
		/*if (ret1 != null && !"update".equals(parjson.get("flag"))) {
			return "资源标识符名字已经存在，请重新命名！";//不需要验证
		}*/
		HashMap<String, Object> ret2 = (HashMap<String, Object>) session
				.createDySQLQuery(
						"ComRescatalogRecord.queryRescataenByEnAndId", json1)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.uniqueResult();
		if (ret2 != null && !"update".equals(parjson.get("flag"))) {
			return "资源英文名字已经存在，请重新命名！";
		}
		HashMap<String, Object> ret3 = (HashMap<String, Object>) session
				.createDySQLQuery("ComRescatalog.queryAllById", json1)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.uniqueResult();
		if ("insert".equals(json1.get("mode")) && ret2 != null
				&& ret3.get("comrescatalogid") != "") {
			return "数据类代号重复！";
		}
		return "SUCCESS";
	}
}
