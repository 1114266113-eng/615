package com.sunsheen.hkbp.rs.catalog.publish.factorys;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jboss.seam.ScopeType;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.Scope;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.log.SysLog;
import com.sunsheen.hearken.common.logic.utils.CommonUtils;
import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.jfids.system.base.composite.dao.IDao;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.CommonUtil;

@Name("com.sunsheen.hkbp.rs.catalog.publish.factorys.BackToRegis")
@Scope(ScopeType.SESSION)
public class BackToRegis {
	public static final IDao dao = CommonUtil.getServiceFromScaDomain("DaoComponent",IDao.class);
	/**
	 * 修改资料集状态为待审核。
	 * @param map 构件需要
	 * @param hashMap 审核通过资料集信息
	 * @return 有提示信息的Map
	 */
	@WebRemote
	public Map<String,Object> backToRe(HashMap<String,Object> map,HashMap<String,Object> hashMap){
		Map<String,Object> retMap = new HashMap<String,Object>(); //需要返回的Map
		DBSession session = (DBSession) dao.getSession();
		String id = (String) hashMap.get("id"); //需要审核通过的资料集id
		String rescataname = (String) hashMap.get("rescataname");//需要审核通过的资料集名字
		//获取用户名id
		String userid = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getId();
		String username = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		//String sql1 = "update com_rescatalog_record set state = '00' where  comrescatalogid=?";
		try {
			//session.createSQLQuery(sql1).setString(0, id).executeUpdate();
			HashMap<String,Object> paramsMap = new HashMap<String,Object>();
			paramsMap.put("userid", userid);
			paramsMap.put("username", username);
			paramsMap.put("comrescatalogid", id);
			
			session.createDySQLQuery("CatalogCheck.rebackCatalogFromPublish", paramsMap).executeUpdate();
			
			SysLog.saveOpLog("资源目录发布", "1", "修改", "退回了"+rescataname+"到注册步骤", "com_rescatalog_record", id, "成功");
		} catch (Exception e) {
			SysLog.saveOpLog("资源目录审核", "1", "修改", "退回了"+rescataname+"到注册步骤", "com_rescatalog_record", id, "失败");
			retMap.put("retcode", CommonUtils.FAILURE);
			retMap.put("retmsg", "操作失败！");
			e.printStackTrace();
			return retMap;
		}
		retMap.put("retcode", CommonUtils.SUCCESS);
		retMap.put("retmsg", "操作成功！");
		return retMap;
	} 
	
	/**
	 * 批量返回资料集到注册步骤
	 * @param map
	 * @param hashList
	 * @return
	 */
	@WebRemote
	public Map<String,Object> backToReBatch(HashMap<String,Object> map,HashMap<String,Object> hashMaps){
		Map<String,Object> retMap = new HashMap<String,Object>(); //需要返回的Map
		ArrayList hashList = (ArrayList)hashMaps.get("data");
		DBSession session = (DBSession) dao.getSession();
		StringBuffer sb = new StringBuffer();
		boolean reFlag = true;
		retMap.put("retcode", CommonUtils.SUCCESS);
		retMap.put("retmsg", "操作成功！");
		//获取用户名id
		String userid = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getId();
		String username = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		for (int i = 0; i < hashList.size(); i++) {
			HashMap<String, Object> hashMap = (HashMap<String, Object>)hashList.get(i);
			session.beginTransaction();//开始事务
			String id = (String) hashMap.get("id"); //需要审核通过的资料集id
			String rescataname = (String) hashMap.get("rescataname");//需要审核通过的资料集名字
			//String sql1 = "update com_rescatalog_record set state = '00' where  comrescatalogid=?";
			try {
				//session.createSQLQuery(sql1).setString(0, id).executeUpdate();
				HashMap<String,Object> paramsMap = new HashMap<String,Object>();
				paramsMap.put("userid", userid);
				paramsMap.put("username", username);
				paramsMap.put("comrescatalogid", id);
				
				session.createDySQLQuery("CatalogCheck.rebackCatalogFromPublish", paramsMap).executeUpdate();
				
				SysLog.saveOpLog("资源目录发布", "1", "修改", "退回了"+rescataname+"到注册步骤", "com_rescatalog_record", id, "成功");
				session.commit();
			} catch (Exception e) {
				session.rollback();
				sb.append(hashMap.get("rescataname")+"["+hashMap.get("id")+"]:资料集退回到注册步骤失败："+e.getMessage()+"\n");
				SysLog.saveOpLog("资源目录审核", "1", "修改", "退回了"+rescataname+"到注册步骤", "com_rescatalog_record", id, "失败");
				retMap.put("retcode", CommonUtils.FAILURE);
				retMap.put("retmsg", "操作失败！");
				e.printStackTrace();
				reFlag=false;
			}
			
		}
		
		if(!reFlag){//说明存在错误
			retMap.put("retcode", ReturnMsg.FAIL_CODE);
			retMap.put("retmsg", "执行完毕！但有错误！其中:\n"+sb.toString()+"以上资料集发布失败。");
		}
		
		
		
		return retMap;
	}
}
