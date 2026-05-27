package com.sunsheen.hkbp.rs.resource;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;


import org.hibernate.transform.Transformers;

import com.alibaba.fastjson.JSON;
import com.sunsheen.hearken.common.commondb.CommonDBUtils;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.servlet.Servlet;
import com.sunsheen.jfids.util.DataBaseUtil;


@Servlet(value = "/data/InsertCatalogsByFileServlet.svt", anonymous = true)
public class InsertCatalogsByFileServlet extends HttpServlet {
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		doPost(req, resp);
	}

	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		resp.setCharacterEncoding("UTF-8");
		resp.setHeader("content-type", "text/html;charset=UTF-8");
		Map<String, Object> ret = new HashMap<String,Object>();
		//首先获取解析类型
		String analisisType = req.getParameter("analisisType");
		if(analisisType==null||analisisType.equals("")){
			ret.put("retcode", "500");
			ret.put("retmsg", "无解析类型！！");
			PrintWriter pw = null;
			String jsonStr=JSON.toJSONString(ret);
			pw = resp.getWriter();
			pw.write(jsonStr);
			pw.close();
			return;
		}
		if(analisisType.equals("ddl")){//建表语句sql文件解析
			ret = analisisDDL(req);
		}else if(analisisType.equals("dql")){//查询语句sql文件解析
			ret = analisisDQL(req);
		}
		if(ret.get("retcode").equals("500")){
			PrintWriter pw = null;
			String jsonStr=JSON.toJSONString(ret);
			pw = resp.getWriter();
			pw.write(jsonStr);
			pw.close();
			return;
		}
		PrintWriter pw = null;
		
		String jsonStr=JSON.toJSONString(ret);
		
		pw = resp.getWriter();
		pw.write(jsonStr);
		pw.close();
		
	}
	/**
	 * 解析DDL语句的方法
	 * @param req
	 * @return
	 */
	public Map<String, Object> analisisDDL(HttpServletRequest req){
		Map<String, Object> ret = new HashMap<String,Object>();
		String fileName = "";
		try {
			fileName = new String(req.getParameter("fileName").getBytes("ISO-8859-1"),"UTF-8");
		} catch (UnsupportedEncodingException e1) {
			// TODO 自动生成的 catch 块
			e1.printStackTrace();
			ret.put("retcode", "500");
			ret.put("retmsg", "编码-解析文件名失败！");
			return ret;
		}//解决中文乱码导致文件找不到的问题
		String catalogType = req.getParameter("catalogType");
		String tableType = req.getParameter("tableType");
		String filePath = Configs.get("DataCatalogsConfig.fileUploadPath")+fileName;
		String needLeftName = req.getParameter("needLeftName");
		String leftName = req.getParameter("leftName");
		
		AnalysisOracleSqlScriptToCreateGPTable ao = new AnalysisOracleSqlScriptToCreateGPTable();
		//解析文件并返回表信息
		List<Map<String,Object>> allTablesInfo = ao.getTableImfo(filePath);
		if(allTablesInfo==null||allTablesInfo.size()==0){
			ret.put("retcode", "500");
			ret.put("retmsg", "sql文件解析有误！");
			return ret;
		}
		HashMap<String, Object> assemblyParametersMap = assemblyParameters(allTablesInfo,catalogType,tableType,needLeftName,leftName);
		//根据解析出的对象，组装参数，准备新增
		
		try {
			ret = InsertCatalogsByFile.insertCatalogs((HashMap<String, Object>)assemblyParametersMap.get("formData"), (List<HashMap<String,Object>>)assemblyParametersMap.get("gridData"),fileName);
		} catch (Exception e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
			ret.put("retcode", "500");
			ret.put("retmsg", "组装资料集信息失败！");
			return ret;
		}
		return ret;
	}
	
	public Map<String,Object> analisisDQL(HttpServletRequest req){
		Map<String, Object> ret = new HashMap<String,Object>();
		String fileName = "";
		String catalogName = "";
		try {
			fileName = new String(req.getParameter("fileName").getBytes("ISO-8859-1"),"UTF-8");
			catalogName = new String(req.getParameter("catalogName").getBytes("ISO-8859-1"),"UTF-8");
		} catch (UnsupportedEncodingException e1) {
			// TODO 自动生成的 catch 块
			e1.printStackTrace();
			ret.put("retcode", "500");
			ret.put("retmsg", "编码-解析文件名失败！");
			return ret;
		}//解决中文乱码导致文件找不到的问题
		String connectId = req.getParameter("connectId");
		String tableName = req.getParameter("tableName");
		String catalogType = req.getParameter("catalogType");
		String tableType = req.getParameter("tableType");
		String filePath = Configs.get("DataCatalogsConfig.fileUploadPath")+fileName;
		//String catalogName = req.getParameter("catalogName");
		//根据连接id获取数据库连接信息
		DBSession session = DataBaseUtil.getHibernateSession();
		Map<String, Object> arg1 = new HashMap<String, Object>();
		arg1.put("connect_id", connectId);
		HashMap connectMap = (HashMap) session.createDySQLQuery("ConnectionMgr.getConnMsgById", arg1)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		//根据数据库连接信息获取连接对象
		CommonDBUtils cu = new CommonDBUtils();
		Connection conn = null;
		try {
			conn = cu.getDBConnection(connectMap);
		} catch (Exception e1) {
			// TODO 自动生成的 catch 块
			e1.printStackTrace();
			ret.put("retcode", "500");
			ret.put("retmsg", "获取数据库连接失败！"+e1.getMessage());
			return ret;
		}
		AnalysisSelectSqlScriptToCreateGPTable ao = new AnalysisSelectSqlScriptToCreateGPTable();
		//解析文件并返回表信息
		Map<String,Object> allTablesInfoMap = ao.getTableImfo(filePath,conn);
		if(allTablesInfoMap.get("retcode").equals("500")){
			return allTablesInfoMap;
		}
		List<Map<String,Object>> allTablesInfo = (List<Map<String,Object>>)allTablesInfoMap.get("retdata");
		
		HashMap<String, Object> assemblyParametersMap = assemblyParametersForDQL(allTablesInfo,catalogType,tableType,connectId,tableName,catalogName);
		//根据解析出的对象，组装参数，准备新增
		
		try {
			ret = InsertCatalogsByFile.insertCatalogs((HashMap<String, Object>)assemblyParametersMap.get("formData"), (List<HashMap<String,Object>>)assemblyParametersMap.get("gridData"),fileName);
		} catch (Exception e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
			ret.put("retcode", "500");
			ret.put("retmsg", "组装资料集信息失败！");
			return ret;
		}
		return ret;
	}
	
	public HashMap<String, Object> assemblyParameters(List<Map<String,Object>> allTablesInfo,String catalogType,String tableType,String needLeftName,String leftName){
		HashMap<String, Object> parametersData = new HashMap<String, Object>();
		//parametersData.put("formData", value);
		HashMap<String, Object> formData = new HashMap<String, Object>();
		formData.put("catalogType", catalogType);
		List<HashMap<String, Object>> gridData = new ArrayList<HashMap<String, Object>>();
		//组装gridData
		for (int i = 0; i < allTablesInfo.size(); i++) {
			Map<String,Object> tableInfo = allTablesInfo.get(i);
			HashMap<String, Object> gridDataMap = new HashMap<String, Object>();
			
			List<HashMap<String, Object>> fieldDataList = new ArrayList<HashMap<String, Object>>();
			if(needLeftName=="1"||needLeftName.equals("1")){//若需要添加前缀
				leftName = leftName.trim();
			}else{
				leftName = "";
			}
			gridDataMap.put("catalogname", leftName+tableInfo.get("tableName"));
			gridDataMap.put("catalogName", leftName+tableInfo.get("tableName"));
			gridDataMap.put("tabletype", tableType);
			gridDataMap.put("targetTableName", leftName+tableInfo.get("tableName"));
			//循环该map
			for (Map.Entry<String, Object> entry : tableInfo.entrySet()) { 
				HashMap<String, Object> fieldDataMap = new HashMap<String, Object>();
				if(entry.getKey().equals("tableName")){
					continue;
				}
				
				
				String field_type = entry.getValue().toString();
				fieldDataMap.put("remarks", entry.getKey());
				fieldDataMap.put("name_item", entry.getKey());
				//处理type
				if(field_type.indexOf("(")>-1){//若含有括号
					if(field_type.contains("number")||field_type.contains("numeric")){
						if(field_type.indexOf(",")>-1){
							//fieldDataMap.put("datatype", field_type);
							fieldDataMap.put("length", field_type.substring(field_type.indexOf("(")+1, field_type.indexOf(",")));
							fieldDataMap.put("columnPrecision", field_type.substring(field_type.indexOf("(")+1, field_type.indexOf(",")));
							fieldDataMap.put("columnScale", field_type.substring(field_type.indexOf(",")+1, field_type.indexOf(")")));
						}else{
							//fieldDataMap.put("datatype", field_type.substring(0, field_type.indexOf("(")));
							fieldDataMap.put("length", field_type.substring(field_type.indexOf("(")+1, field_type.indexOf(")")));
							fieldDataMap.put("columnPrecision", field_type.substring(field_type.indexOf("(")+1, field_type.indexOf(")")));
							fieldDataMap.put("columnScale", "0");
						}
					}else{
						
						fieldDataMap.put("length", field_type.substring(field_type.indexOf("(")+1, field_type.indexOf(")")));
						fieldDataMap.put("columnPrecision", "0");
						fieldDataMap.put("columnScale", "0");
					}
					fieldDataMap.put("datatype", field_type.substring(0, field_type.indexOf("(")));
				}else{//若没有括号，则直接用
					fieldDataMap.put("length", "");
					fieldDataMap.put("datatype", field_type);
					fieldDataMap.put("columnPrecision", "0");
					fieldDataMap.put("columnScale", "0");
				}
				fieldDataList.add(fieldDataMap);
				
			  //System.out.println("Key = " + entry.getKey() + ", Value = " + entry.getValue()); 
			}
			gridDataMap.put("fieldDataList", fieldDataList);
			gridData.add(gridDataMap);
		}
		parametersData.put("formData", formData);
		parametersData.put("gridData", gridData);
		//循环组装
		return parametersData;
	}
	
	/**
	 * 
	 * @param allTablesInfo
	 * @param catalogType
	 * @param tableType
	 * @param connectionId
	 * @param tableName
	 * @param catalogName
	 * @return
	 */
	public HashMap<String, Object> assemblyParametersForDQL(List<Map<String,Object>> allTablesInfo,String catalogType,String tableType,String connectionId,String tableName,String catalogName){
		HashMap<String, Object> parametersData = new HashMap<String, Object>();
		//parametersData.put("formData", value);
		HashMap<String, Object> formData = new HashMap<String, Object>();
		formData.put("catalogType", catalogType);
		HashMap<String, Object> gridDataMap = new HashMap<String, Object>();
		List<HashMap<String, Object>> gridData = new ArrayList<HashMap<String, Object>>();
		gridDataMap.put("fieldDataList", allTablesInfo);
		gridDataMap.put("catalogname", catalogName);
		gridDataMap.put("catalogName", catalogName);
		gridDataMap.put("tabletype", tableType);
		gridDataMap.put("targetTableName", tableName);
		gridData.add(gridDataMap);
		
		parametersData.put("formData", formData);
		parametersData.put("gridData", gridData);
		//循环组装
		return parametersData;
	}
}
