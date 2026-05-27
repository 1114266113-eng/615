package com.sunsheen.jfids.bigdata.ssdi.second.further;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.alibaba.fastjson.JSON;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.servlet.Servlet;

@Servlet("/data/FileComboServlet.svt")
public class FileComboServlet extends HttpServlet{
	
	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		try {
			req.setCharacterEncoding("utf-8");
			resp.setCharacterEncoding("utf-8");
			//设置http输出格式  
			resp.setContentType("text/html;charset=utf-8");
		} catch (UnsupportedEncodingException e1) {
			e1.printStackTrace();
		}
		String dir = Configs.get("DBCfg.uploadPath");
		String fname =req.getParameter("remote_name");
		String inway =  req.getParameter("inway");
		List<String> sourceList = new ArrayList<>();
		if(fname!=null&&fname.trim().length()>0){
			fname =  dir + File.separator + fname;
			sourceList = FileShemaParse.getSchema(fname, inway);
		}
		List<Map<String, String>> dataList = new ArrayList();
		Map<String,String> map = null;
		for(String  s  : sourceList){
			map = new HashMap<>();
			map.put("code", s);
			map.put("text", s);
			dataList.add(map);
		}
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
