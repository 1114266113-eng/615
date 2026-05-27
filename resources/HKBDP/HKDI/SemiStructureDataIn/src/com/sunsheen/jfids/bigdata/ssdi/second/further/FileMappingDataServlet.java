package com.sunsheen.jfids.bigdata.ssdi.second.further;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import net.sf.json.JSONArray;
import net.sf.json.JSONObject;

import com.alibaba.fastjson.JSON;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.servlet.Servlet;

@Servlet("/data/FileMappingDataServlet.svt")
public class FileMappingDataServlet extends HttpServlet {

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
		String fname = req.getParameter("remote_name");
		String source_name = req.getParameter("source_name");
		String source_id = req.getParameter("source_id");
		String source_classid = req.getParameter("source_classid");
		String inway =  req.getParameter("inway");
		List<String> sourceList = new ArrayList<>();
		List<Map<String,String>> targetList = new ArrayList<>();
		if(fname!=null&&fname.trim().length()>0){
			fname = dir + File.separator + fname;
			System.out.println("上传的文件：fname: " + fname);
			sourceList = FileShemaParse.getSchema(fname, inway);
			System.out.println("文件解析的列： " + sourceList.toString());
		}
		if(source_id!=null&&source_id.trim().length()>0){
			targetList = SourceDataFieldParse.execute(source_id);
		}
		List<Map<String,String>> retList = dataReform(sourceList,targetList);
		Map<String, Object> metaData = designMeta();
		String data = gridMapData(retList, metaData);
		PrintWriter out = null;
		try {
			out = resp.getWriter();
		} catch (IOException e) {
			e.printStackTrace();
		}
		out.println(data);
		out.flush(); // 必须有这行，不然页面不会显示
		out.close();
	}

	private List<Map<String,String>> dataReform(List<String> sourceList,List<Map<String,String>> targetList){
		LinkedList<Map<String,String>> linkList =null;
		if(targetList==null||targetList.size()==0){
			return new ArrayList<>();
		}else if(sourceList==null||sourceList.size()==0){
			return targetList;
		}else{
			linkList  = new LinkedList<>();
			for(Map<String,String> dataMap : targetList){
				String target = dataMap.get("target_field").toUpperCase();
				if(sourceList.contains(target)){
					dataMap.put("source", target);
					linkList.addLast(dataMap);
				}else{
					linkList.addFirst(dataMap);
				}
			}
			return linkList;
		}
	}
	
	
	public void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		doGet(req, resp);
	}

	public void init() throws ServletException {

	}

	public static String gridMapData(List<Map<String, String>> retList,
			Map<String, Object> metaData) {
		Map<String, Object> gridMap = new HashMap<String, Object>();
		gridMap.put("metaData", metaData);
		gridMap.put("data", JSONArray.fromObject(retList));
		gridMap.put("count", retList.size());
		String data = JSONObject.fromObject(gridMap).toString();
		return data;
	}

	/*
	 * 设计表格列模型
	 */
	public static Map<String, Object> designMeta() {
		List<Map<String, Object>> keyList = new ArrayList<>();
		String[] metatitle = { "target_field", "target_type", "target_name",
				"source" };
		for (String str : metatitle) {
			Map<String, Object> map = new HashMap<>();
			map.put("name", str);
			keyList.add(map);
		}
		Map<String, Object> metaData = new HashMap<>();
		metaData.put("fields", keyList);
		metaData.put("totalProperty", "count");
		metaData.put("root", "data");
		return metaData;
	}

	private void closeIgnoreIO(AutoCloseable c) {
		if (c != null) {
			try {
				c.close();
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
	}
}
