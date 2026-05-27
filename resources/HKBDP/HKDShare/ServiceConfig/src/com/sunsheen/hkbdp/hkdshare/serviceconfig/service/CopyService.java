package com.sunsheen.hkbdp.hkdshare.serviceconfig.service;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;
import com.sunsheen.hearken.common.log.SysLog;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.system.sysman.ISysUser;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbdp.hkdshare.serviceconfig.service.CopyService")
public class CopyService{
	@WebRemote
	
	public Map<String, Object> copyone(HashMap<String, Object> data) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		DBSession session = DataBaseUtil.getHibernateSession();
		ISysUser user=Session.getCurrUser();
		String userid=user.getId();
		String username=user.getUsername();
		//java.sql.Connection con = session.connection();//获取jdbc连接
		//java.sql.Connection con = session.disconnect();
		java.sql.Connection con = DataBaseUtil.getConnection();
		Map<String,Object> mapService =(Map<String, Object>) session.createDySQLQuery("CopyService.selectService", data).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询服务主表
		Map<String,Object> mapCount =(Map<String, Object>) session.createDySQLQuery("CopyService.selectCount", data).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询个数
		List<Map<String,Object>> listItem =session.createDySQLQuery("CopyService.selectItemRel", data).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询服务参数
		List<Map<String,Object>> listCatalog =session.createDySQLQuery("CopyService.selectCatalogRel", data).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询关联资料集
		String newCode=mapCount.get("count").toString();//新服务编号
		UUID uuid =UUID.randomUUID();
		String newserviceID=uuid.toString().replace("-", "");//新服务ID
		SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");//设置日期格式
		String dates=df.format(new Date());// new Date()为获取当前系统时间
		try {
				con.setAutoCommit(false); // 插入数据库
				if(listItem.size()>0){
					PreparedStatement psss = null;
					String sqlinsert="insert into share_service_item " +
							"(service_item_id,service_id,item_detail_id,dataitemcode,dataitemname,datatype,data_item,dataneed,content,handleway,memo)" +
							"  values(?,?,?,?,?,?,?,?,?,?,?)";	
					psss = con.prepareStatement(sqlinsert);
					for(int i =0; i < listItem.size() ; i++){
						UUID uuid1 =UUID.randomUUID();
						String uuids = uuid1.toString().replace("-", "");
						psss.setString(1, uuids);
						psss.setString(2, newserviceID);
						psss.setString(3, PutNullObj.putnull(listItem.get(i).get("item_detail_id")));
						psss.setString(4, PutNullObj.putnull(listItem.get(i).get("dataitemcode")));
						psss.setString(5, PutNullObj.putnull(listItem.get(i).get("dataitemname")));
						psss.setString(6, PutNullObj.putnull(listItem.get(i).get("datatype")));
						psss.setString(7, PutNullObj.putnull(listItem.get(i).get("data_item")));
						psss.setString(8, PutNullObj.putnull(listItem.get(i).get("dataneed")));
						psss.setString(9, PutNullObj.putnull(listItem.get(i).get("content")));
						psss.setString(10, PutNullObj.putnull(listItem.get(i).get("handleway")));
						psss.setString(11, PutNullObj.putnull(listItem.get(i).get("memo")));
						psss.addBatch();
					}
					psss.executeBatch();
				}
				else{
					System.out.println("没有参数!");
				}
				if(listCatalog.size()>0){
					PreparedStatement pssss = null;
					String sqlinsert2="insert into share_rescatalog_detail " +
							"(rescatalog_detail_id,service_id,rescatalogid,memo,type)" +
							"  values(?,?,?,?,?)";	
					pssss = con.prepareStatement(sqlinsert2);
					for(int i =0; i < listCatalog.size() ; i++){
						UUID uuid1 =UUID.randomUUID();
						String uuids = uuid1.toString().replace("-", "");
						pssss.setString(1, uuids);
						pssss.setString(2, newserviceID);
						pssss.setString(3, PutNullObj.putnull(listCatalog.get(i).get("rescatalogid")));
						pssss.setString(4, PutNullObj.putnull(listCatalog.get(i).get("memo")));
						pssss.setString(5, PutNullObj.putnull(listCatalog.get(i).get("type")));
						pssss.addBatch();
					}
					pssss.executeBatch();
				}
				else{
					System.out.println("没有关联资料集!");
				}
				PreparedStatement pss = null;
				String sqlinsert3="insert into share_service " +
						"(service_id,servicecode,servicename,applyid,applyname,apply_type,applyway,service_type,serviceway,service_catalog_id,serviceinfo,publish_date,"
						+ "startdate,enddate,state,memo)" +
						"  values('"+newserviceID+"','"+newCode+"',"+PutNullObj.putnull2(mapService.get("servicename"))+","+PutNullObj.putnull2(mapService.get("applyid"))+","+PutNullObj.putnull2(mapService.get("applyname"))+""
								+ ","+PutNullObj.putnull2(mapService.get("apply_type"))+","+PutNullObj.putnull2(mapService.get("applyway"))+","+PutNullObj.putnull2(mapService.get("service_type"))+","+PutNullObj.putnull2(mapService.get("serviceway"))+""
										+ ","+PutNullObj.putnull2(mapService.get("service_catalog_id"))+","+PutNullObj.putnull2(mapService.get("serviceinfo"))+",'"+dates+"'"
												+ ",'"+df.format(mapService.get("startdate"))+"','"+df.format(mapService.get("enddate"))+"','00',"+PutNullObj.putnull2(mapService.get("memo"))+")";	
				pss = con.prepareStatement(sqlinsert3);
				pss.executeUpdate();
				con.commit();
				ret.put("retcode", "1");
				ret.put("retmsg", "操作成功！");
				/*
				 * 拷贝接口文档
				 */
				HashMap<String,Object> mapword=new HashMap<String,Object>();
				mapword.put("service_id", newserviceID);
				String webserurl=data.get("webserurl")+"";
				String resturl=data.get("resturl")+"";
				mapword.put("webserurl", webserurl);
				mapword.put("resturl", resturl);
				ServiceWord uploadword=new ServiceWord();
				Map<String,Object> uploadwords=uploadword.createServiceWord(data,mapword);
				SysLog.saveOpLog("服务接口配置", "0", "新增", "复制新增了服务接口："+newCode, "share_service", newserviceID, "成功");
			} catch (SQLException e) {
				SysLog.saveOpLog("服务接口配置", "0", "新增", "复制新增了服务接口：："+newCode, "share_service",newserviceID, "失败");
				e.printStackTrace();
				con.rollback();
				session.rollback();
				ret.put("retcode", "0");
				ret.put("retmsg", "操作失败！");
			}
		return ret;
	}
}
