package com.sunsheen.hkbp.rs.resource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;

import com.sunsheen.hearken.common.commondb.CommonDBUtils;
import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbp.rs.resource.InsertCatalogsByFile")
public class InsertCatalogsByFile extends InsertCatalogs{
	public static Map<String, Object> insertCatalogs(HashMap<String, Object> formData,
			List<HashMap<String, Object>> gridData,String fileName) throws Exception{
		DBSession session=DataBaseUtil.getHibernateSession();
		Map<String, Object> retMsg = new HashMap<String, Object>();
		retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
		retMsg.put("retmsg", "执行完毕！");
		boolean reFlag = true;
		StringBuffer sb = new StringBuffer();
		String created_user_id = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getId();
		String created_user_name = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		HashMap<String,Object> paramsMap = null;
		//循环
		for(int i=0;i<gridData.size();i++){
			HashMap<String, Object> catalogData = gridData.get(i);
			//首先检查该资料集
			HashMap<String, Object> checkCatalogsResult = checkCatalogs(gridData.get(i));
			if(checkCatalogsResult.get("retcode").toString().equals(ReturnMsg.FAIL_CODE+"")){
				reFlag = false;
				sb.append(catalogData.get("catalogname")+"["+catalogData.get("targetTableName")+"]:"+checkCatalogsResult.get("retmsg")+"\n");
				continue;
			}
			String comCatalogId = UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32);//资源目录id
			paramsMap = new HashMap<String, Object>();
			//
			paramsMap.put("connectids", Configs.get("CatalogConfig.connectionid"));
			paramsMap.put("created_user_id", created_user_id);
			paramsMap.put("created_user_name", created_user_name);
			paramsMap.put("comCatalogId", comCatalogId);
			session.beginTransaction();
			
			try{
				session.createDySQLQuery("CatalogsInsertMix.insertComRescatalogRecord", setComRescatalogRecordMap(paramsMap,formData,catalogData,fileName)).executeUpdate();
				
				session.createDySQLQuery("CatalogsInsertMix.insertComCataTypeRelRecord", setComCataTypeRelRecordMap(paramsMap,formData,catalogData)).executeUpdate();
				
				insertComClassItemReal(session,paramsMap,formData,catalogData);
				//组装资料集和字段关联
				session.commit();
			}catch(Exception e){
				reFlag = false;
				e.printStackTrace();
				sb.append(catalogData.get("catalogname")+"["+catalogData.get("targetTableName")+"]:"+e.getMessage()+"\n");
				session.rollback();
			}
		}
			
		if(!reFlag){//说明存在错误
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "执行完毕！但有错误！其中:\n"+sb.toString()+"以上资料集新增失败。");
		}
		return retMsg;
	}
	public static void insertComClassItemReal(DBSession session,HashMap<String, Object> paramsData,
			HashMap<String, Object> formData,HashMap<String, Object> gridData) throws Exception{
		List fieldsDatas = (List)gridData.get("fieldDataList");
		for (int i = 0; i < fieldsDatas.size(); i++) {
			session.createDySQLQuery("CatalogsInsert.comClassItemRelInsert", setComClassItemRelMap(paramsData,formData,gridData,(HashMap)fieldsDatas.get(i))).executeUpdate();
		}
		
	}
	
	
	public static HashMap<String,Object> checkCatalogs(HashMap<String, Object> catalogMsg){
		DBSession session=DataBaseUtil.getHibernateSession();
		HashMap<String, Object> retMsg = new HashMap<String, Object>();
		retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
		retMsg.put("retmsg", "执行完毕！");
		boolean reFlag = true;
		StringBuffer sb = new StringBuffer();
		Map<String, Object> checkParam = new HashMap<String, Object>();
		checkParam.put("rescatacode", catalogMsg.get("targetTableName").toString().toLowerCase());
		checkParam.put("rescataen", catalogMsg.get("targetTableName").toString().toLowerCase());
		checkParam.put("rescataname", catalogMsg.get("catalogName"));
		checkParam.put("dataclassid", catalogMsg.get("targetTableName").toString().toUpperCase()+"TAB");
		checkParam.put("dataclassname", catalogMsg.get("catalogName"));
		checkParam.put("tabletype", catalogMsg.get("tabletype"));
		//首先检查com_rescatalog_record是否有重复数据(带上schema查询)
		HashMap<String, Object> ret1 = (HashMap<String, Object>) session
				.createDySQLQuery(
						"CatalogsCheck.checkComRescatalogRecord", checkParam)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.uniqueResult();
		if (ret1 != null && (Integer.parseInt(ret1.get("tnum").toString())>0)) {
			sb.append(checkParam.get("rescataname")+"["+checkParam.get("rescatacode")+"]:已存在！\n");
			reFlag = false;
		}
		if(!reFlag){//说明存在错误
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "有错误！"+sb.toString());
		}
		
		return retMsg;
	}
	
	public static HashMap<String,Object> setComRescatalogRecordMap(HashMap<String, Object> paramsData,
			HashMap<String, Object> formData,HashMap<String, Object> gridData,String FileName){
		HashMap<String,Object> comRescatalogRecordMap = new HashMap<String,Object>();
		comRescatalogRecordMap.put("comrescatalogid", paramsData.get("comCatalogId"));
		comRescatalogRecordMap.put("rescatacode", gridData.get("targetTableName"));
		comRescatalogRecordMap.put("rescataen", gridData.get("targetTableName"));
		comRescatalogRecordMap.put("rescataname", gridData.get("catalogName"));
		comRescatalogRecordMap.put("tabletype", gridData.get("tabletype"));
		//comRescatalogRecordMap.put("dataclassid", paramsData.get("tableCode"));
		comRescatalogRecordMap.put("dataclassname", gridData.get("catalogName"));
		comRescatalogRecordMap.put("memo", "通过【"+FileName+"】脚本创建");
		comRescatalogRecordMap.put("created_user_id", paramsData.get("created_user_id"));
		comRescatalogRecordMap.put("created_user_name", paramsData.get("created_user_name"));
		comRescatalogRecordMap.put("last_updated_user_id", paramsData.get("created_user_id"));
		comRescatalogRecordMap.put("last_updated_user_name", paramsData.get("created_user_name"));
		return comRescatalogRecordMap;
	}
}
