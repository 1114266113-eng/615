package com.sunsheen.hkbdp.hkdshare.servicerightmgr;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.log.SysLog;
import com.sunsheen.hkbdp.hkdshare.servicecommon.RecordSysLog;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbdp.hkdshare.servicerightmgr.UserService")
public class UserService {
	@WebRemote
	/*
	 * 添加权限
	 * dataUser:用户列表
	 * dataCatalog:资料集列表
	 * dataService:服务列表
	 */
	public  HashMap<String, Object> addroot(List<HashMap<String, Object>> dataUser,List<HashMap<String, Object>> dataCatalog,List<HashMap<String, Object>> dataService,List<HashMap<String, Object>> allCatalog,List<HashMap<String, Object>> allService) throws Exception{
		HashMap<String, Object> ret = new HashMap<String, Object>();
		if(dataUser.size()<=0){
			ret.put("retcode", "0");
			ret.put("retmsg", "请选择用户！");
			return ret;
		}
		System.out.println("dataUser:"+dataUser.size()+" dataCatalog:"+dataCatalog.size()+" dataService:"+dataService.size());
		List<HashMap<String, Object>> dataResult=new ArrayList<HashMap<String, Object>>();//新增权限
		List<HashMap<String, Object>> delResult=new ArrayList<HashMap<String, Object>>();//删除权限
		for(int i = 0 ; i < dataUser.size(); i++){
			String catalog = ",";
			String service = ",";
			Map<String, Object> mapUser=dataUser.get(i);
			HashMap<String, Object> delMap=new HashMap<String, Object>();
			for(int j = 0 ; j < dataCatalog.size() ; j++){
				HashMap<String, Object> mapCatalog=new HashMap<String, Object>();
				mapCatalog.put("catalogid", dataCatalog.get(j).get("catalogid"));
				mapCatalog.put("userid", mapUser.get("userid"));
				mapCatalog.put("username", mapUser.get("username"));
				mapCatalog.put("usetype", dataCatalog.get(j).get("usetype"));
				dataResult.add(mapCatalog);
			}
			for(int l = 0 ; l < dataService.size() ; l++){
				HashMap<String, Object> mapService=new HashMap<String, Object>();
				mapService.put("service_id", dataService.get(l).get("service_id"));
				mapService.put("userid", mapUser.get("userid"));
				mapService.put("username", mapUser.get("username"));
				mapService.put("usetype", dataService.get(l).get("usetype"));
				dataResult.add(mapService);
			}
			for(int j = 0 ; j < allCatalog.size() ; j++){
				catalog = catalog + ",'" +  allCatalog.get(j).get("catalogid")+"'";
			}
			if(catalog.length()>2){
				catalog = catalog.substring(2);
			}
			for(int l = 0 ; l < allService.size() ; l++){
				service = service + ",'" +  allService.get(l).get("service_id")+"'";
			}
			if(service.length()>2){
				service = service.substring(2);
			}
			delMap.put("userid", mapUser.get("userid"));
			delMap.put("catalogid", catalog);
			delMap.put("service_id", service);
			delResult.add(delMap);
		}
		System.out.println("dataResultSize:"+dataResult.size());
		DBSession session = DataBaseUtil.getStatelessHibernateSession(); 
		session.beginTransaction();
		String id = "";
		try {
			for(int i = 0 ; i < delResult.size(); i++){//先删除权限
				Map<String, Object> mapResult=delResult.get(i);
				if(mapResult.get("catalogid").toString().length()>1){
					String sql = "delete from share_service_user where catalogid in("+mapResult.get("catalogid")+")and userid='"+mapResult.get("userid")+"' and usetype='11'";
					session.createSQLQuery(sql).executeUpdate();
					//session.createDySQLQuery("UserService.delCatalog", mapResult).executeUpdate();
				}
				if(mapResult.get("service_id").toString().length()>1){
					String sql = "delete from share_service_user where service_id in("+mapResult.get("service_id")+")and userid='"+mapResult.get("userid")+"'and usetype='00'";
					session.createSQLQuery(sql).executeUpdate();
					//session.createDySQLQuery("UserService.delService", mapResult).executeUpdate();
				}
			} 		
			for(int i = 0 ; i < dataResult.size(); i++){//添加权限
				Map<String, Object> mapResult=dataResult.get(i);
				String uuids=UUID.randomUUID().toString().replace("-", "");
				id = uuids;
				mapResult.put("uuids", uuids);
				session.createDySQLQuery("UserService.addCatalog", mapResult).executeUpdate();
				RecordSysLog.equals("服务接口用户授权", "0", "新增", "给"+mapResult.get("username")+"用户新增了权限", "share_service_user", uuids, "成功");
			} 		
			session.commit();
			ret.put("retcode", "1");
			ret.put("retmsg", "操作成功！");
		} catch (Exception e) {
			e.printStackTrace();
			ret.put("retcode", "0");
			ret.put("retmsg", "操作失败");
			session.rollback();			
			// TODO: handle exception
		}finally{
			
			session.close();    //关闭连接
		}
		return ret;
	}
	/*
	 * 删除权限
	 */
	@WebRemote
	public  HashMap<String, Object> delroot(List<HashMap<String, Object>> data) throws Exception{
		HashMap<String, Object> ret = new HashMap<String, Object>();
		DBSession session = DataBaseUtil.getStatelessHibernateSession(); 
		List<HashMap<String, Object>> datas=data;
		session.beginTransaction();
		try {
			for(int i=0;i<datas.size();i++){
				Map<String, Object> data1=datas.get(i);
				String sql = "delete from share_service_user where catalogid in("+data1.get("catalogid")+")and userid='"+data1.get("userid")+"' and usetype='11'";
				session.createSQLQuery(sql).executeUpdate();
				//session.createDySQLQuery("UserService.delCatalog", data1).executeUpdate();
				RecordSysLog.equals("服务接口用户授权", "2", "删除", "给"+data1.get("username")+"用户删除了权限", "share_service_user","", "成功");
			} 		
			session.commit();
			ret.put("retcode", "1");
			ret.put("retmsg", "操作成功！");
		} catch (Exception e) {
			e.printStackTrace();
			ret.put("retcode", "0");
			ret.put("retmsg", "操作失败");
			session.rollback();			
			// TODO: handle exception
		}finally{
			
			session.close();    //关闭连接
		}
		return ret;
	}
}
