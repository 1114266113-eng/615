package com.sunsheen.hkbdst.servlet;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;




import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.sunsheen.hkbdst.hkdts.sqltool.SqlTool;
import com.sunsheen.jfids.system.servlet.Servlet;


@Servlet(value = "/data/SqlToolServlet.svt", anonymous = true)
public class SqlToolServlet extends HttpServlet {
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
		SqlTool st = new SqlTool();
		PrintWriter pw = null;
		
		//Gson gson = new Gson();
		
		String jsonStr="";
		try{
			if(toolFlag.equals("getDBTreeData")){
				resultList = getDBTreeData(st,req.getParameter("dbType"));
			}else if(toolFlag.equals("getDataFromSql")){
				resultList = getDataFromSql(st,req.getParameter("dbType"),req.getParameter("sql"),req.getParameter("thePage"));
			}else if(toolFlag.equals("getDataCountFromSql")){
				resultList = getDataFromSql(st,req.getParameter("dbType"),"select count(a.*) as tcount from ("+req.getParameter("sql")+")a ",req.getParameter("thePage"));
			}
			
			//jsonStr = gson.toJson(resultList);
			//jsonStr = JSON.toJSONString(resultList);
			jsonStr = JSON.toJSONStringWithDateFormat(resultList, "yyyy-MM-dd HH:mm:ss", SerializerFeature.WriteDateUseDateFormat);
		}catch(Exception e){
			Map resultMap = new HashMap();
			resultMap.put("code", "500");
			resultMap.put("msg", e.getMessage());
			//resp.sendError(500, e.getMessage());
			//jsonStr = gson.toJson(resultMap);
			//jsonStr = JSON.toJSONString(resultMap);
			jsonStr = JSON.toJSONStringWithDateFormat(resultMap, "yyyy-MM-dd HH:mm:ss", SerializerFeature.WriteDateUseDateFormat);
			//jsonStr = 
		}
		//System.out.println("jsonStr="+jsonStr);
		pw = resp.getWriter();
		pw.write(jsonStr);
		pw.close();
		
	}
	
	public List getDBTreeData(SqlTool st,String dbType){
		return st.getDBTree(dbType);
	}
	
	public List getDataFromSql(SqlTool st,String dbType,String sql,String thePage) throws Exception{
		Map parMap = new HashMap();
		parMap.put("dbType", dbType);
		parMap.put("sql", sql);
		parMap.put("thePage", thePage);
		
		return (List)st.doSqlString(parMap).get("data");
	}
}
