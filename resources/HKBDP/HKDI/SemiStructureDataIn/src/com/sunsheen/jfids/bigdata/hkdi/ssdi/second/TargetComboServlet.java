package com.sunsheen.jfids.bigdata.hkdi.ssdi.second;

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

import org.hibernate.transform.Transformers;

import com.alibaba.fastjson.JSON;
import com.mongodb.MongoClient;
import com.sunsheen.jfids.bigdata.hkdi.ssdi.commons.MongoUtils;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.servlet.Servlet;
import com.sunsheen.jfids.util.DataBaseUtil;
@Servlet("/data/TargetComboServlet.svt")
public class TargetComboServlet extends HttpServlet{
	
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
		String connectionid = req.getParameter("connectionid");
		String intablename = req.getParameter("intablename");
		PrintWriter out = null;
		try {
			out = resp.getWriter();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		out.println(JSON.toJSONString(dataList(connectionid,intablename)));
		out.flush(); // 必须有这行，不然页面不会显示
		out.close();
	}
	
	private List<Map<String,String>> dataList(String connectionid,String intablename){
		Map<String,String> dataMap = sourceData(connectionid,intablename);
		List<Map<String,String>> retList = new ArrayList<>();
		if(connectionid==null||intablename==null){
			return  retList;
		}
		Map<String,String> map = null;
		for(Map.Entry<String, String> entry : dataMap.entrySet()){
			map = new HashMap<>();
			map.put("code", entry.getKey());
			map.put("text", entry.getKey());
			retList.add(map);
		}
		return retList;
	}

	private Map<String,String> sourceData(String connectionid,String intablename){
		 Map<String,String> retMap = new HashMap<>();
		 DBSession session = DataBaseUtil.getHibernateSession();
		 String sql = "	select connect_method,database_name,db_server_ip,db_server_port,db_username,db_password "
		 		+ "from db_config_connect where connect_id='"+connectionid+"'";
		 Map<String,Object> dataMap  = (Map<String, Object>) session.createSQLQuery(sql).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		 if(dataMap==null||dataMap.size()==0){
			 return retMap;
		 }
		 String connect_method = dataMap.get("connect_method")+"";
		 String username = dataMap.get("db_username")+"";
		 String password = dataMap.get("db_password")+"";
		 String ip = dataMap.get("db_server_ip")+"";
		 String port =  dataMap.get("db_server_port")+"";
		 String database = dataMap.get("database_name")+"";
		 MongoUtils mongo = new MongoUtils();
		 MongoClient client;
		 if(connect_method.equals("Y")){
			 client = mongo.getMongoWithSasl(username, password, ip, port, database);
		 }else{
			 client = mongo.getMongo(ip, port);
		 }
		 retMap = mongo.getFields(mongo.getDataBase(client, database), intablename);
		 return retMap;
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
