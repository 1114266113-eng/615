package com.sunsheen.hkbp.rs.catalog.check;

import java.util.ArrayList;
import java.util.HashMap;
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

@Name("com.sunsheen.hkbp.rs.catalog.check.Check")
@Scope(ScopeType.SESSION)
public class Check {
	public static final IDao dao = CommonUtil.getServiceFromScaDomain("DaoComponent",IDao.class);
	/**
	 * 修改版本资料集和其对应的元数据状态为待发布。
	 * @param map 构件需要
	 * @param hashMap 审核通过资料集信息
	 * @return 有提示信息的Map
	 */
	@WebRemote
	public Map<String,Object> pass(HashMap<String,Object> map,HashMap<String,Object> hashMap){
		Map<String,Object> retMap = new HashMap<String,Object>(); //需要返回的Map
		DBSession session = (DBSession) dao.getSession();
		String id = (String) hashMap.get("id"); //需要审核通过的资料集id
		String rescataname = (String) hashMap.get("rescataname");//需要审核通过的资料集名字
		String sql1 = "update com_rescatalog_record set state = '15' where  comrescatalogid=?";
		//注释 180619 因元数据不在本系统管理，故无此操作
		//String sql2 = "update com_data_item set state = '15' where state='05' and comdataitemid in (select dataitemid from com_class_item_rel where rescataid=?)";
		try {
			session.createSQLQuery(sql1).setString(0, id).executeUpdate();
			//注释 180619 因元数据不在本系统管理，故无此操作
			//session.createSQLQuery(sql2).setString(0, id).executeUpdate();
			SysLog.saveOpLog("资源目录审核", "1", "修改", "审核通过了资源目录"+rescataname, "com_rescatalog_record", id, "成功");
		} catch (Exception e) {
			SysLog.saveOpLog("资源目录审核", "1", "修改", "审核通过了资源目录"+rescataname, "com_rescatalog_record", id, "失败");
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
	 * 修改版本资料集和其对应的元数据状态为退回。
	 * @param map
	 * @param hashMap 需要退回的资料集信息
	 * @return
	 */
	@WebRemote
	public Map<String,Object> reback(HashMap<String,Object> map,HashMap<String,Object> hashMap){
		Map<String,Object> retMap = new HashMap<String,Object>();//需要返回的map
		DBSession session = (DBSession) dao.getSession();
		String id = (String) hashMap.get("id");//需要审核退回的资料集id
		String rescataname = (String) hashMap.get("rescataname");//需要审核退回的资料集名称
		String state = (String) hashMap.get("state"); //需要审核退回的资料集的状态
		String s = "10"; //资料集被退回后的状态为10
		if(state!=null&&!"".equals(state.trim())&&state.trim().equals("45")){
			s = "40";	//资料集更新提交后 退回的状态为40
		}
		String comment = (String) hashMap.get("comment");
		//获取用户名id
		String userid = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getId();
		String username = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		//String sql1 = "update com_rescatalog_record set comment=?,state = '"+s+"' where comrescatalogid=?";
		//注释 180619 因元数据不在本系统管理，故无此操作
		//String sql2 = "update com_data_item set state = '10' where state='05' and comdataitemid in (select dataitemid from com_class_item_rel where rescataid=?)";
		try {
			HashMap<String,Object> paramsMap = new HashMap<String,Object>();
			paramsMap.put("comment", comment);
			paramsMap.put("state", s);
			paramsMap.put("userid", userid);
			paramsMap.put("username", username);
			paramsMap.put("comrescatalogid", id);
			
			session.createDySQLQuery("CatalogCheck.rebackCatalog", paramsMap).executeUpdate();
			
			//session.createSQLQuery(sql1).setString(0, comment).setString(1, id).executeUpdate();
			//注释 180619 因元数据不在本系统管理，故无此操作
			//session.createSQLQuery(sql2).setString(0, id).executeUpdate();
			SysLog.saveOpLog("资源目录审核", "1", "修改", "审核退回了资源目录"+rescataname, "com_rescatalog_record", id, "成功");
		} catch (Exception e) {
			SysLog.saveOpLog("资源目录审核", "1", "修改", "审核退回了资源目录"+rescataname, "com_rescatalog_record", id, "失败");
			retMap.put("retcode", CommonUtils.FAILURE);
			retMap.put("retmsg", "操作失败！");
			e.printStackTrace();
			return retMap;
		}
		retMap.put("retcode", CommonUtils.SUCCESS);
		retMap.put("retmsg", "操作成功！");
		return retMap;
	}
	
	@WebRemote
	public Map<String,Object> passCatalogs(HashMap<String,Object> map) throws Exception{
		Map<String,Object> retMsg = new HashMap<String,Object>();//需要返回的map
		retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
		retMsg.put("retmsg", "执行完毕！");
		DBSession session = (DBSession) dao.getSession();
		boolean reFlag = true;
		//获取所有需要提交注册的资料集
		ArrayList catalogs = (ArrayList) map.get("gridData");
		StringBuffer sb = new StringBuffer();
		//循环
		//获取用户名id
		String userid = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getId();
		String username = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		for(int i=0;i<catalogs.size();i++){
			try{
				((Map)catalogs.get(i)).put("userid", userid);
				((Map)catalogs.get(i)).put("username", username);
				session.createDySQLQuery("CatalogCheck.updateCatalogByCheck", (Map)catalogs.get(i)).executeUpdate();
				SysLog.saveOpLog("资源目录审核", "1", "修改", "审核通过了资源目录"+((Map)catalogs.get(i)).get("rescataname"), "com_rescatalog_record", ((Map)catalogs.get(i)).get("comrescatalogid").toString(), "成功");
			}catch(Exception e){
				reFlag = false;
				e.printStackTrace();
				sb.append(((Map)catalogs.get(i)).get("rescataname")+"["+((Map)catalogs.get(i)).get("comrescatalogid")+"]:"+e.getMessage()+"\n");
				SysLog.saveOpLog("资源目录审核", "1", "修改", "审核通过了资源目录"+((Map)catalogs.get(i)).get("rescataname"), "com_rescatalog_record", ((Map)catalogs.get(i)).get("comrescatalogid").toString(), "失败");
			}
		}
			
		if(!reFlag){//说明存在错误
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "执行完毕！但有错误！其中:\n"+sb.toString()+"以上资料集通过失败。");
		}
		
		return retMsg;
	} 
}
