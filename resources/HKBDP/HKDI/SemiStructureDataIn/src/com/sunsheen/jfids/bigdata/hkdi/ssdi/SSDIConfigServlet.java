package com.sunsheen.jfids.bigdata.hkdi.ssdi;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.drools.lang.dsl.DSLMapParser.mapping_file_return;
import org.hibernate.transform.Transformers;

import com.alibaba.fastjson.JSONArray;
import com.sunsheen.hearken.common.commondb.MongoDBUtils;
import com.sunsheen.hkbdst.hkdts.sqltool.SqlTool;
import com.sunsheen.jfids.gson.Gson;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.servlet.Servlet;
import com.sunsheen.jfids.util.DataBaseUtil;

import net.sf.json.JSONObject;

@Servlet(value = "/data/SSDIConfigServlet.svt", anonymous = true)
public class SSDIConfigServlet extends HttpServlet {
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		doPost(req, resp);
	}

	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		resp.setCharacterEncoding("UTF-8");
		resp.setHeader("content-type", "text/html;charset=UTF-8");
		String toolFlag = req.getParameter("toolFlag");
		List resultList = new ArrayList();
		MongoDBUtils mdbUtils = new MongoDBUtils();
		PrintWriter pw = null;
		try{
			if(toolFlag.equals("getTablesByDB")){
				resultList = getTablesByDB(mdbUtils,req.getParameter("dbconnectionid"));
			}
			pw = resp.getWriter();
			Gson gson = new Gson();
			pw.write(gson.toJson(resultList));
		}catch(Exception e){
			e.printStackTrace();
			pw.write("");
		}finally{
			if (pw != null)
				pw.close();
		}
		
	}
	
	public List getTablesByDB(MongoDBUtils mdbUtils,String dbconnectionid) throws Exception{
		//查询连接信息
		DBSession session=DataBaseUtil.getHibernateSession();
		HashMap<String, Object> dataMap = new HashMap<String, Object>();
		dataMap.put("connect_id", dbconnectionid);
		Map SourceMap = (HashMap<String, Object>) session.createDySQLQuery("ConnectionMgr.getConnMsgById",dataMap).
				setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询接入任务信息
		
		return mdbUtils.getTablesByDB(SourceMap);
	}
	
	
	public List getFieldsByTable(MongoDBUtils mdbUtils,String dbconnectionid,String tableName) throws Exception{
		//return mdbUtils.getFieldsByTable(getConnectMap(dbconnectionid), tableName);
		return null;
	}
	
	public Map getConnectMap(String connectionId){
		DBSession session=DataBaseUtil.getHibernateSession();
		HashMap<String, Object> dataMap = new HashMap<String, Object>();
		dataMap.put("connect_id", connectionId);
		return (HashMap<String, Object>) session.createDySQLQuery("ConnectionMgr.getConnMsgById",dataMap).
				setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询接入任务信息
	}
}
