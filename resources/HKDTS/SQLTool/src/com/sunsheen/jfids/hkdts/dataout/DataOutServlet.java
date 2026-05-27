package com.sunsheen.jfids.hkdts.dataout;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;



import com.sunsheen.hkbdst.hkdts.sqltool.SqlTool;
import com.sunsheen.jfids.gson.Gson;
import com.sunsheen.jfids.system.servlet.Servlet;


@Servlet(value = "/data/DataOutServlet.svt", anonymous = true)
public class DataOutServlet extends HttpServlet {
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		doPost(req, resp);
	}

	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		Map resultMap = new HashMap();
		resultMap.put("code", "200");
		resultMap.put("msg", "成功！");
		
		resp.setCharacterEncoding("UTF-8");
		resp.setHeader("content-type", "text/html;charset=UTF-8");
		req.setCharacterEncoding("UTF-8");
		String connectionid = req.getParameter("connid");
		String sqltext =URLDecoder.decode(req.getParameter("sqltext"), "UTF-8");
		String configId = req.getParameter("configId");
		resultMap.put("data", configId);
		PrintWriter pw = null;
		
		Gson gson = new Gson();
		String jsonStr="";
		try{
			DataOut dataOut = new DataOut();
			dataOut.doDataOut(connectionid,sqltext,configId);
			
			
		}catch(Exception e){
			e.printStackTrace();
			resultMap.put("code", "500");
			resultMap.put("msg", e.getMessage());
			//resp.sendError(500, e.getMessage());
			
			//jsonStr = 
		}finally{
			jsonStr = gson.toJson(resultMap);
		}
		
		pw = resp.getWriter();
		pw.write(jsonStr);
		pw.close();
		
	}
}
