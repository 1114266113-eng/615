package com.sunsheen.hkbp.rs.catalog.update;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jboss.seam.ScopeType;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.Scope;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.logic.utils.CommonUtils;
import com.sunsheen.jfids.system.base.composite.dao.IDao;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.CommonUtil;

@Name("com.sunsheen.hkbp.rs.catalog.update.SaveTypeRel")
@Scope(ScopeType.SESSION)
public class SaveTypeRel {
	public static final IDao dao = CommonUtil.getServiceFromScaDomain("DaoComponent",IDao.class);
	/**
	 * 保存资料集与元数据和资源目录的关联信息。
	 * @param list1 构件需要
	 * @param list2 构件需要
	 * @param hashMap 用户需要更新的资料集信息
	 * @return
	 */
	@WebRemote
	public Map<String,Object> save(List list1,List list2,HashMap<String,Object> hashMap){
		Map<String,Object> retMap = new HashMap<String,Object>();//需要返回的Map
		DBSession session = (DBSession) dao.getSession();
		String id = hashMap.get("comrescatalogid").toString(); //新版本资料集 id
		String f_id = hashMap.get("f_id").toString(); //资料集的父版本id
		String insertSql = "insert into com_cata_type_rel_record(rescatatypeid,rescataid,rescataname,roottype) select rescatatypeid,?,rescataname,roottype from com_cata_type_rel where rescataid=?";
		String insertItem = "insert into com_class_item_rel(rescataid,dataitemid,name,name_en,name_item,datatype,data_item_type,data_item_type2,length,state,statetext,data_item_memo) select ?,dataitemid,name,name_en,name_item,datatype,data_item_type,data_item_type2,length,state,statetext,data_item_memo from com_class_item_rel where rescataid=?";
		try {
			session.createSQLQuery(insertSql).setString(0, id).setString(1, f_id).executeUpdate();
			session.createSQLQuery(insertItem).setString(0, id).setString(1, f_id).executeUpdate();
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
}
