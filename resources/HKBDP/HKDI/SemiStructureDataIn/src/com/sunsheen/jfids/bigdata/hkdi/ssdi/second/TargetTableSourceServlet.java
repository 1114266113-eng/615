package com.sunsheen.jfids.bigdata.hkdi.ssdi.second;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.alibaba.fastjson.JSON;
import com.sunsheen.jfids.system.servlet.Servlet;

@Servlet("/data/TargetTableSourceServlet.svt")
public class TargetTableSourceServlet extends HttpServlet {

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		String key = req.getParameter("key");
		if (key == null) {
			key = "";
		}
		List<Map<String, String>> dataList = TableSourceController.filter(key);
		PrintWriter out = null;
		try {
			out = resp.getWriter();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		out.println(JSON.toJSONString(dataList));
		out.flush(); // 必须有这行，不然页面不会显示
		out.close();
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		doGet(req, resp);
	}

	@Override
	public void init() throws ServletException {
		// TODO 自动生成的方法存根
		super.init();
	}

}
