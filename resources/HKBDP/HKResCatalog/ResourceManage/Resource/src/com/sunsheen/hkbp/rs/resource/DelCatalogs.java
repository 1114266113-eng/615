package com.sunsheen.hkbp.rs.resource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbp.rs.resource.DelCatalogs")
public class DelCatalogs {
	@WebRemote
	public static Map<String, Object> delCatalogs(HashMap<String, Object> map) throws Exception{
		DBSession session=DataBaseUtil.getHibernateSession();
		Map<String, Object> retMsg = new HashMap<String, Object>();
		retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
		retMsg.put("retmsg", "删除成功！");
		boolean reFlag = true;
		//获取所有需要删除资料集
		ArrayList catalogs = (ArrayList) map.get("gridDatas");
		StringBuffer sb = new StringBuffer();
		
		//循环
		for(int i=0;i<catalogs.size();i++){
			try{
				
				session.createDySQLQuery("ComRescatalogRecord.delComRescataLogRecord", (Map)catalogs.get(i)).executeUpdate();
				session.createDySQLQuery("ComRescatalogRecord.delComCataTypeRelRecord", (Map)catalogs.get(i)).executeUpdate();
				session.createDySQLQuery("ComRescatalogRecord.delComClassItemRel", (Map)catalogs.get(i)).executeUpdate();
			}catch(Exception e){
				reFlag = false;
				e.printStackTrace();
				sb.append(((Map)catalogs.get(i)).get("rescataname")+"["+((Map)catalogs.get(i)).get("comrescatalogid")+"]:"+e.getMessage()+"\n");
			}
		}
			
		if(!reFlag){//说明存在错误
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "执行完毕！但有错误！其中:\n"+sb.toString()+"以上资料集删除失败。");
		}
		return retMsg;
	}
}
