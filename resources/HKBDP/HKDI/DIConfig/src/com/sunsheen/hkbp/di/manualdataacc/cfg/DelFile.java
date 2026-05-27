package com.sunsheen.hkbp.di.manualdataacc.cfg;



import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.bigplus.store.client.HDFSStoreClient;
import com.sunsheen.jfids.bigplus.store.client.IStoreClient;
import com.sunsheen.jfids.bigplus.store.path.IStorePath;
import com.sunsheen.jfids.bigplus.store.path.StorePathUtils;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
/**
 * @since	2017/6/21
 * @author liuepi
 *
 */
@Name("com.sunsheen.hkbp.di.manualdataacc.cfg.DelFile")
public class DelFile {
	@WebRemote
	public Map<String,Object> del(Map<String,Object> map){
		Map<String,Object> retMap=new HashMap<String, Object>();
		try {
			//hdfs上删除文件
			String hdfsPath=map.get("hdfs_dir_address").toString();
			IStoreClient storeClient = new HDFSStoreClient();
			IStorePath sp = StorePathUtils.getStorePath(hdfsPath);
			storeClient.delete(sp);
			//数据库中删除记录
			DBSession session=DataBaseUtil.getHibernateSession();
			session.createSQLQuery("delete from in_unsda_config where configid='"+map.get("configid")+"'").executeUpdate();
			retMap.put("retCode", 1);
			retMap.put("retMes", "删除成功！");
			return retMap;
		} catch (Exception e) {
			retMap.put("retCode", 0);
			retMap.put("retMes", "删除失败！");
			e.printStackTrace();
			return retMap;
		}
	}
}
