package com.sunsheen.jfids.hkac.controller;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.apache.commons.io.FileUtils;
import org.codehaus.jackson.JsonGenerationException;
import org.codehaus.jackson.map.JsonMappingException;

import com.sunsheen.jfids.gson.Gson;
import com.sunsheen.jfids.hkac.entities.Classfy;
import com.sunsheen.jfids.hkac.entities.CompNode;
import com.sunsheen.jfids.hkac.entities.Classfy.Item;
import com.sunsheen.jfids.hkac.service.CompProcesser;
import com.sunsheen.jfids.hkac.service.CompXMLParser;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.system.servlet.Servlet;

@Servlet("/data/TypeListServlet.svt")
public class TypeListServlet extends HttpServlet{
	
	

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		// TODO 自动生成的方法存根
		doPost(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		resp.setCharacterEncoding("UTF-8");
		resp.setContentType("text/plain; charset=utf-8");
		PrintWriter out = resp.getWriter();
		
		String dataString = getData();
		
		out.write(dataString);
		out.flush();
	}
	
	private String getData(){
		/*try {
			return FileUtils.readFileToString(new File("D:/tmp/files/Json数据文件/test.json"));
		} catch (IOException e) {
			e.printStackTrace();
			return null;
		}*/
		
		Path xmlPath;
		HttpSession session = Session.getHttpSession(); 
		String configPath = session.getServletContext().getRealPath(Configs.get("Paths.xmlPath")); 
		try {
			xmlPath = Paths.get(configPath);
			List<CompNode> nodes = ClassfyListServlet.processer.getXML(xmlPath, new Predicate<CompNode>(){

				@Override
				public boolean test(CompNode t) {
					return t.getPayload().getType().equals(ClassfyManagment.TYPE);
				}
			});
			return CompXMLParser.mapper.writeValueAsString(generateCombolist(nodes));
		} catch (IOException e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
		}
		return null;
		
	}
	
	private List<Map<String, Object>> generateCombolist(List<CompNode> nodes) {
		List<Map<String, Object>> dataList = new LinkedList<Map<String,Object>>();
		Map<String, Object> item = null;
		for (CompNode node : nodes) {
			item = new HashMap<>();
			item.put("code", node.getId());
			item.put("text", node.getId());
			dataList.add(item);
		}
		return dataList;
	}
	
}
