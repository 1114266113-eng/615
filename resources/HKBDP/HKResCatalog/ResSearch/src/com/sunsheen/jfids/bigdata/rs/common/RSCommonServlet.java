package com.sunsheen.jfids.bigdata.rs.common;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.hibernate.transform.Transformers;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sunsheen.hearken.common.commondb.CommonDBUtils;
import com.sunsheen.hkbp.di.exe.TaskExeMgr;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.servlet.Servlet;
import com.sunsheen.jfids.util.DataBaseUtil;
@Servlet(value = "/RSCommonServlet.svt",anonymous = true)
public class RSCommonServlet extends HttpServlet{
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		doPost(req, resp);
	}

	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		resp.setCharacterEncoding("UTF-8");
		resp.setHeader("content-type", "text/html;charset=UTF-8");
		String reqType = "";
		// 使用反射机制获取在本类中声明了的方法
		HashMap<String,Object> reqMap = null;
		HashMap<String,Object> resMap = new HashMap<String,Object>();
		resMap.put("retCode", "200");
		Method method = null;
		try {
			//解析前台传入的参数
			reqMap = requestJsonToMap(req);
			reqType = reqMap.get("reqType").toString();
			if(reqType.equals("")){
				throw new Exception("获取调用方法失败！");
			}
            // 使用反射机制获取在本类中声明了的方法
            method = getClass().getDeclaredMethod(reqType, HashMap.class);
            // 执行方法
            resMap = (HashMap<String,Object>)method.invoke(this, reqMap);
        } catch (Exception e) {
        	e.printStackTrace();
        	resMap.put("retCode", "500");
        	resMap.put("retMsg", "请求有误！"+e.getMessage());
        }
		
		PrintWriter pw = null;
		String jsonStr=JSON.toJSONString(resMap);
		
		pw = resp.getWriter();
		pw.write(jsonStr);
		pw.close();
		
	}
	
	public HashMap<String,Object> moveCatalogs(HashMap reqMap){
		DBSession session = DataBaseUtil.getHibernateSession();
		//声明变量
		boolean reFlag = true;					//	标识此次批量操作是否有异常产生
		
		StringBuffer sb = new StringBuffer();	//	保存此次批量操作的所有的异常信息
		String errorIndex = "";
		String noIndex = "";
		JSONObject reqMsgMap =  (JSONObject) reqMap.get("reqData");
		JSONArray reqMsgArray = (JSONArray)reqMsgMap.get("catalogList");
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		Connection sourceCon = null;
		String rescatatypeid = reqMsgMap.getString("catalogType");
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "移动完毕！无错误");
		for (int i = 0; i < reqMsgArray.size(); i++) {
			String rescataid = "";
			String rescataName = "";
			session.beginTransaction();
			try {
			
			
				JSONObject reqMsgArrayMap = reqMsgArray.getJSONObject(i);
				rescataid = reqMsgArrayMap.getString("comrescatalogid");
				rescataName = reqMsgArrayMap.getString("dataclassname");
				if(rescatatypeid == ""){
					throw new Exception("资源目录id为空");
				}else if(rescataid == ""){
					throw new Exception("资料集id为空");
				}else if(rescataName == ""){
					throw new Exception("资料集名称为空");
				}
				HashMap paramMap = new HashMap();
				paramMap.put("rescatatypeid", rescatatypeid);
				paramMap.put("rescataid", rescataid);
				session.createDySQLQuery("ComCatalog.moveCatalog", paramMap).executeUpdate();
				//update 2019-01-07 在移动时修改其摘要“通过资料集移动”
				paramMap.put("comrescatalogid", rescataid);
				//首先获取原memo
				String memo = "通过资料集移动";
				HashMap<String,Object> memoMap = null;
				try{
					memoMap = (HashMap<String, Object>) session.createDySQLQuery("ComCatalog.getCatalogMemo",paramMap).
						setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
				}catch(Exception e){
					e.printStackTrace();
					memoMap = null;
				}
				if(memoMap!=null&&memoMap.get("memo")!=null){
					memo = memoMap.get("memo").toString() + " | " + memo;
				}
				paramMap.put("memo", memo);
				session.createDySQLQuery("ComCatalog.updateCatalogMemo", paramMap).executeUpdate();
				session.createDySQLQuery("ComCatalog.updateCatalogRecordMemo", paramMap).executeUpdate();
				session.commit();
			} catch (Exception e) {
				session.rollback();
				reFlag = false;
				sb.append(rescataName+"["+rescataid+"]:资料集移动失败："+e.getMessage()+"\n");
				e.printStackTrace();
			}finally{
				
			}
		}
		if(!reFlag){//说明存在错误
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "执行完毕！但有错误！其中:\n"+sb.toString());
		}
		
		return resMsgMap;
	}
	
	
	
	
	public HashMap requestJsonToMap(HttpServletRequest request) throws Exception{
		
		BufferedReader streamReader = new BufferedReader( new InputStreamReader(request.getInputStream(), "UTF-8"));
		StringBuilder responseStrBuilder = new StringBuilder();
		String inputStr;
		while ((inputStr = streamReader.readLine()) != null){
			responseStrBuilder.append(inputStr);
		}
		return JSONObject.parseObject(responseStrBuilder.toString(), HashMap.class); 
	}
}
