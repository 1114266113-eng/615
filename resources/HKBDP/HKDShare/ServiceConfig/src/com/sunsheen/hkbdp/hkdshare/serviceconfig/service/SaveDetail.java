package com.sunsheen.hkbdp.hkdshare.serviceconfig.service;

import java.util.HashMap;
import java.util.List;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.IdsDataBaseUtil;
@Name("com.sunsheen.hkbdp.hkdshare.serviceconfig.service.SaveDetail")
public class SaveDetail {
	@WebRemote
	public HashMap<String, Object> insertDetail(HashMap<String, Object>taskData,String serviceid) throws Exception {
		HashMap<String, Object> ret = new HashMap<String, Object>();
		List<HashMap<String, Object>> gridList = (List<HashMap<String, Object>>) taskData.get("data");
		if(gridList == null || gridList.isEmpty()){
			ret.put("retcode", '0');
			ret.put("retmsg", "数据错误！");
			return ret;
		}
		int account = 0;
		DBSession hibernateSession =  IdsDataBaseUtil.getHibernateSession();
		try {
			for (int i = 0; i < gridList.size(); i++) {
				HashMap<String, Object> hashMap = gridList.get(i);
				String resid = hashMap.get("comrescatalogid").toString();
				System.out.println("11111111"+resid);
				hashMap.put("resid", resid);
				hashMap.put("id", serviceid);
				int n  = hibernateSession.createDySQLQuery("DataTree.insertResShare", hashMap).executeUpdate();
				if(n > 0 ){
					account++;
				}
			}
			if(account > 0 ){
				ret.put("retcode", '1');
				ret.put("retmsg", "数据保存成功！");
			}
		} catch (Exception e) {
			ret.put("retcode", '0');
			ret.put("retmsg", "数据保存失败!");
		}
		return ret;
	}
	@WebRemote
	public HashMap<String, Object> insertItem(HashMap<String, Object>taskData,String serviceid) throws Exception {
		HashMap<String, Object> ret = new HashMap<String, Object>();
		List<HashMap<String, Object>> gridList = (List<HashMap<String, Object>>) taskData.get("data");
		if(gridList == null || gridList.isEmpty()){
			ret.put("retcode", '0');
			ret.put("retmsg", "数据错误！");
			return ret;
		}
		int account = 0;
		DBSession hibernateSession =  IdsDataBaseUtil.getHibernateSession();
		try {
			for (int i = 0; i < gridList.size(); i++) {
				HashMap<String, Object> hashMap = gridList.get(i);
				String item_detail_id = hashMap.get("item_detail_id").toString();
				String dataitemcode = hashMap.get("dataitemcode").toString();
				String dataitemname = hashMap.get("dataitemname").toString();
				String content = hashMap.get("content").toString();
				String examples = hashMap.get("examples").toString();
				String handleway = hashMap.get("handleway").toString();
				String datatype = hashMap.get("datatype").toString();
				String data_item = hashMap.get("data_item").toString();
				String dataneed = hashMap.get("dataneed").toString();
				hashMap.put("item_detail_id", item_detail_id);
				hashMap.put("dataitemcode", dataitemcode);
				hashMap.put("dataitemname", dataitemname);
				hashMap.put("content", content);
				hashMap.put("examples", examples);
				hashMap.put("handleway", handleway);
				hashMap.put("datatype", datatype);
				hashMap.put("data_item", data_item);
				hashMap.put("id", serviceid);
				hashMap.put("dataneed", dataneed);
				int n  = hibernateSession.createDySQLQuery("Item.insertShareItem", hashMap).executeUpdate();
				if(n > 0 ){
					account++;
				}
			}
			if(account > 0 ){
				ret.put("retcode", '1');
				ret.put("retmsg", "数据保存成功！");
			}
		} catch (Exception e) {
			ret.put("retcode", '0');
			ret.put("retmsg", "数据保存失败!");
		}
		return ret;
	}
}
