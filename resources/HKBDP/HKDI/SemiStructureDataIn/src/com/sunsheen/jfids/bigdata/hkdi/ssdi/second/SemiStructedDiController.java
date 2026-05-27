package com.sunsheen.jfids.bigdata.hkdi.ssdi.second;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.jfids.bigdata.hkdi.ssdi.commons.DBUtils;
import com.sunsheen.jfids.bigdata.hkdi.ssdi.second.dataparse.CsvParser;
import com.sunsheen.jfids.bigdata.hkdi.ssdi.second.dataparse.ExcelParser;
import com.sunsheen.jfids.bigdata.hkdi.ssdi.second.dataparse.Parser;
import com.sunsheen.jfids.bigdata.hkdi.ssdi.second.dataparse.XmlParser;
import com.sunsheen.jfids.pm.web.rest.api.BaseAPI;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Path("semiStruct/deal")
@Name("ssdi.second.SemiStructedDiController")
public class SemiStructedDiController extends BaseAPI{

	@WebRemote
	public Map<String, Object> save(Map<String, Object> dataMap) {
		Map<String, Object> retMsg = new HashMap<>();
		DBSession session = DataBaseUtil.getHibernateSession();
		Map<String, Object> map = (Map<String, Object>) dataMap.get("form");
		String in_ss_config_name = map.get("in_ss_config_name") + "";
		String inway = map.get("inway") + "";
		String remote_name = map.get("remote_name") + "";
//		String intable = map.get("intable") + "";
		String source_name =  map.get("source_name") + "";
		String source_id = map.get("source_id")+"";
		String uuid = UUID.randomUUID().toString().replaceAll("-", "");
		map.put("intable", source_name);
		map.put("dataclassid", source_id);
		String user_name = com.sunsheen.jfids.system.security.login.Session
				.getCurrUser().getUsername();
		map.put("created_user_name", user_name);
		map.put("last_updated_user_name", user_name);
		map.put("configid", uuid);
		Parser parser = null;
		switch (inway) {
		case "1":
			parser = new ExcelParser();
			map.put("inway", "excel");
			break;
		case "2":
			parser = new CsvParser();
			map.put("inway", "csv");
			break;
		case "3":
			parser = new XmlParser();
			map.put("inway", "xml");
			break;
		}
		map.put("memo", remote_name);
		String dir = Configs.get("DBCfg.uploadPath");
		List<String> fPath = new ArrayList<>();
		for (String s : remote_name.split(",")) {
			fPath.add(dir + File.separator + s);
		}
		// 将配置信息放入数据库
		int flags = session.createDySQLQuery("SSDIQuery.insertConfig", map)
				.executeUpdate();
		List<Map<String, Object>> mapList = (List<Map<String, Object>>) dataMap
				.get("grid");
		if (flags > 0) {
			retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMsg.put("retmsg", "保存成功！");
			for (int i = 0, j = mapList.size(); i < j; i++) {
				mapList.get(i).put("configid", uuid);
				mapList.get(i).put("source_field", mapList.get(i).get("source"));
			}
			boolean flag2 = DBUtils.insertByKeysWith(mapList, "mongo_map_temp");
		} else {
			for (String s : fPath) {
				new File(s).delete();
			}
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "保存失败！");
		}
		return retMsg;

	}

	@WebRemote
	public Map<String, Object> dbsave(Map<String, Object> dataMap) {
		Map<String, Object> retMsg = new HashMap<>();
		DBSession session = DataBaseUtil.getHibernateSession();
		String uuid = UUID.randomUUID().toString().replaceAll("-", "");
		Map<String, Object> map = (Map<String, Object>) dataMap.get("form");
		map.put("inway", "mongodb");
		String user_name = com.sunsheen.jfids.system.security.login.Session
				.getCurrUser().getUsername();
		String source_name =  map.get("source_name") + "";
		String source_id = map.get("source_id")+"";
		map.put("intable", source_name);
		map.put("dataclassid", source_id);
		map.put("created_user_name", user_name);
		map.put("last_updated_user_name", user_name);
		map.put("configid", uuid);
		map.put("dataclassname", map.get("intablename"));
		List<Map<String, Object>> mapList = (List<Map<String, Object>>) dataMap
				.get("grid");
		for(Map<String, Object> m : mapList) {
			if (m.get("increment")!=null && m.get("increment").equals("true")) {
				map.put("incremental", "Y");
				map.put("incremental_field", m.get("target_field"));
				break;
			}
		}
		int flag = session.createDySQLQuery("SSDIQuery.insertConfig", map)
				.executeUpdate();
		if (flag > 0) {
			System.out.println("插入映射表  >>>>>>>>>..");
			for (int i = 0, j = mapList.size(); i < j; i++) {
				mapList.get(i).put("configid", uuid);
			}
			boolean flag2 = DBUtils.insertByKeysWith(mapList, "mongo_map_temp");
			retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMsg.put("retmsg", "保存成功！");
		} else {
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "保存失败，请重试！！");
		}
		return retMsg;
	}

	@WebRemote
	public Map<String, Object> del(Map<String, Object> dataMap) {
		Map<String, Object> retMsg = new HashMap<>();
		DBSession session = DataBaseUtil.getHibernateSession();
		String configid = dataMap.get("configid") + "";
		int flag = session.createDySQLQuery("SSDIQuery.delConfig", dataMap)
				.executeUpdate();
		String sql = "delete from  mongo_map_temp where configid='"+configid+"'";
		session.createSQLQuery(sql).executeUpdate();
		if (flag > 0) {
			retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMsg.put("retmsg", "删除成功！");
		} else {
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "删除失败！");
		}
		return retMsg;
	}
	
	@POST
	@Path("/execute")
	@Produces(MediaType.APPLICATION_JSON)
	public  Response ruleList(@Context HttpServletRequest request) throws SQLException{
		System.out.println("webService");
		Map<String,Object> dataMap = new HashMap<>();
		dataMap.put("in_ss_config_name", request.getParameter("in_ss_config_name"));
		dataMap.put("configid", request.getParameter("configid"));
		dataMap.put("dataclassid", request.getParameter("dataclassid"));
		dataMap.put("inway", request.getParameter("inway"));
		dataMap.put("memo", request.getParameter("memo"));
		dataMap.put("temp_file_address", request.getParameter("temp_file_address"));
		dataMap.put("intable", request.getParameter("intable"));
		return Response.status(200).entity(execute(dataMap)).build();
	}

	@WebRemote
	public Map<String, Object> execute(Map<String, Object> dataMap) throws SQLException {
		Map<String, Object> retMsg = new HashMap<>();
		DBSession session = DataBaseUtil.getHibernateSession();
		String in_ss_config_name = dataMap.get("in_ss_config_name") + "";
		String configid = dataMap.get("configid") + "";
		String dataclassid = dataMap.get("dataclassid") + "";
		String inway = dataMap.get("inway") + "";
		String remote_name = dataMap.get("memo") + "";
		String temp_file_address =  dataMap.get("temp_file_address") + "";
		String intable = dataMap.get("intable") + "";
		Parser parser = null;
		String errors = "";
		Map<String,Object>  stateMap= new HashMap<>();
		stateMap.put("status", "9");
		stateMap.put("errors", "");
		stateMap.put("configid", configid);
		session.createDySQLQuery("SSDIQuery.updateStatus", stateMap)
				.executeUpdate();
		if (!inway.equals("mongodb")) {
			switch (inway) {
			case "excel":
				parser = new ExcelParser();
				break;
			case "csv":
				parser = new CsvParser();
				break;
			case "xml":
				parser = new XmlParser();
				break;
			}
			String dir = Configs.get("DBCfg.uploadPath");
			remote_name = dir + File.separator + remote_name;
			// 解析出文件数据
			List<Map<String, Object>> fileData = parser.parse(remote_name);
			Map<String,Object> dbMap = ConnectionDeal.info(dataclassid);
			Connection conn = (Connection) dbMap.get("connection");
			String schema = dbMap.get("schema") + "";
			String tablename = dbMap.get("tablename") + "";
			Map<String,Object> retMap = null;
			retMsg.put("error", null);
			if(conn!=null){
				if (fileData != null && fileData.size() > 0) {
					fileData = InitDataConver.execute(fileData, configid);
					retMap = DBUtils.commonInsertByKeys(fileData, conn, tablename, schema);
				} else {
					dataMap.put("status", "-1");
					dataMap.put("errors", errors);
					session.createDySQLQuery("SSDIQuery.updateStatus", dataMap)
							.executeUpdate();
					retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
					retMsg.put("retmsg", "文件数据异常： "+temp_file_address+"");
//					String sql = "delete from  mongo_map_temp where configid='"+configid+"'";
//					session.createSQLQuery(sql).executeUpdate();
					return retMsg;
				}
				conn.close();
			}else{
				dataMap.put("status", "-1");
				dataMap.put("errors","目标数据库连接异常：" +  dbMap.get("url"));
				session.createDySQLQuery("SSDIQuery.updateStatus", dataMap)
						.executeUpdate();
				retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
				retMsg.put("retmsg", "采集失败,目标数据库连接异常");
//				String sql = "delete from  mongo_map_temp where configid='"+configid+"'";
//				session.createSQLQuery(sql).executeUpdate();
				return retMsg;
			}
			boolean flag = (boolean) retMap.get("flag");
			// 获取错误信息的文件路径
			if (flag) {
				dataMap.put("status", "1");
				dataMap.put("errors", "成功！！！");
				session.createDySQLQuery("SSDIQuery.updateStatus", dataMap)
						.executeUpdate();
				retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
				retMsg.put("retmsg", "采集成功！");
//				String sql = "delete from  mongo_map_temp where configid='"+configid+"'";
//				session.createSQLQuery(sql).executeUpdate();
			} else {
				dataMap.put("status", "-1");
				dataMap.put("errors", retMap.get("errors"));
				session.createDySQLQuery("SSDIQuery.updateStatus", dataMap)
						.executeUpdate();
				retMsg.put("retcode", ReturnMsg.FAIL_CODE);
				retMsg.put("retmsg", "采集失败,数据入库异常");
//				String sql = "delete from  mongo_map_temp where configid='"+configid+"'";
//				session.createSQLQuery(sql).executeUpdate();
			}
			return retMsg;
		}else{
			Map<String,Object> retMap = MongoDeal.execute(configid,dataclassid);
			boolean flag = (boolean) retMap.get("flag");
			if (flag) {
				dataMap.put("status", "1");
				dataMap.put("errors", "成功！！！");
				session.createDySQLQuery("SSDIQuery.updateStatus", dataMap)
						.executeUpdate();
				retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
				retMsg.put("retmsg", "采集成功！");
//				String sql = "delete from  mongo_map_temp where configid='"+configid+"'";
//				session.createSQLQuery(sql).executeUpdate();
			} else {
				dataMap.put("status", "-1");
				dataMap.put("errors", retMap.get("errors"));
				session.createDySQLQuery("SSDIQuery.updateStatus", dataMap)
						.executeUpdate();
				retMsg.put("retcode", ReturnMsg.FAIL_CODE);
				retMsg.put("retmsg", "采集失败,数据入库异常");
//				String sql = "delete from  mongo_map_temp where configid='"+configid+"'";
//				session.createSQLQuery(sql).executeUpdate();
			}
			return retMsg;
		}
	}

	/**
	 * 将信息添加到配置表
	 * 
	 * @param dataMap
	 * @param session
	 */
	private int insertCfg(Map<String, Object> dataMap, DBSession session) {
		String user_name = com.sunsheen.jfids.system.security.login.Session
				.getCurrUser().getUsername();
		dataMap.put("created_user_name", user_name);
		dataMap.put("last_updated_user_name", user_name);
		dataMap.put("configid", UUID.randomUUID().toString()
				.replaceAll("-", ""));
		return session.createDySQLQuery("SSDIQuery.insertConfig", dataMap)
				.executeUpdate();
	}

}
