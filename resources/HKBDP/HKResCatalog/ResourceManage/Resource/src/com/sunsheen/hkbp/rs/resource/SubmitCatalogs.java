package com.sunsheen.hkbp.rs.resource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbp.rs.resource.SubmitCatalogs")
public class SubmitCatalogs {
	@WebRemote
	public static Map<String, Object> submitCatalogs(HashMap<String, Object> map) throws Exception{
		DBSession session=DataBaseUtil.getHibernateSession();
		Map<String, Object> retMsg = new HashMap<String, Object>();
		retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
		retMsg.put("retmsg", "执行完毕！");
		boolean reFlag = true;
		//获取所有需要提交注册的资料集
		ArrayList catalogs = (ArrayList) map.get("gridData");
		StringBuffer sb = new StringBuffer();
		//获取用户名id
		String userid = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getId();
		String username = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
		//循环
		for(int i=0;i<catalogs.size();i++){
			try{
				//session.createDySQLQuery("ComRescatalogRecord.updateStateOfCatalog", (Map)catalogs.get(i)).executeUpdate();
				
				((Map)catalogs.get(i)).put("userid", userid);
				((Map)catalogs.get(i)).put("username", username);
				session.createDySQLQuery("ComRescatalogRecord.submitCatalogs", (Map)catalogs.get(i)).executeUpdate();
			}catch(Exception e){
				reFlag = false;
				e.printStackTrace();
				sb.append(((Map)catalogs.get(i)).get("rescataname")+"["+((Map)catalogs.get(i)).get("comrescatalogid")+"]:"+e.getMessage()+"\n");
			}
		}
			
		if(!reFlag){//说明存在错误
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "执行完毕！但有错误！其中:\n"+sb.toString()+"以上资料集提交注册失败。");
		}
		return retMsg;
	}
}
