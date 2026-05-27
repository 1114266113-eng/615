package com.sunsheen.jfids.bigdata.hkdi.ssdi.second;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.ws.rs.core.Response;

import com.alibaba.fastjson.JSON;
import com.sunsheen.jfids.system.servlet.Servlet;

@Servlet("/data/SemiStructDataServlet.svt")
public class SemiStructDataServlet extends HttpServlet{

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse resp)
			throws ServletException, IOException {
		SemiStructedDiController controller = new SemiStructedDiController();
//		System.out.println("webService");
		Map<String,Object> dataMap = new HashMap<>();
		dataMap.put("in_ss_config_name", request.getParameter("in_ss_config_name"));
		dataMap.put("configid", request.getParameter("configid"));
		dataMap.put("dataclassid", request.getParameter("dataclassid"));
		dataMap.put("inway", request.getParameter("inway"));
		dataMap.put("memo", request.getParameter("memo"));
		dataMap.put("temp_file_address", request.getParameter("temp_file_address"));
		dataMap.put("intable", request.getParameter("intable"));
		
		PrintWriter out = null;
		try {
			out = resp.getWriter();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		try {
			out.println(JSON.toJSONString(controller.execute(dataMap)));
		} catch (SQLException e) {
			e.printStackTrace();
		}
		out.flush(); // 必须有这行，不然页面不会显示
		out.close();
		 
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		doGet(req, resp);
	}
	
	

}
