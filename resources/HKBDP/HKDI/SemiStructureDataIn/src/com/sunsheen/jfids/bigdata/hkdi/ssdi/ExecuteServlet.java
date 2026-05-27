package com.sunsheen.jfids.bigdata.hkdi.ssdi;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.sunsheen.hkbp.di.exe.HBaseTaskExecute;
import com.sunsheen.jfids.system.servlet.Servlet;

@Servlet(value = "/data/ExecuteServlet.svt", anonymous = true)
public class ExecuteServlet extends HttpServlet {
	
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		doPost(req, resp);
	}
	
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		resp.setCharacterEncoding("UTF-8");
		resp.setHeader("content-type", "text/html;charset=UTF-8");
		HBaseTaskExecute execute = new HBaseTaskExecute();
		String configid = req.getParameter("configid");
		HashMap<String, Object> configInfo = new HashMap<String, Object>();
		configInfo.put("configid", configid);
		execute.execute(configInfo);
	}
}
