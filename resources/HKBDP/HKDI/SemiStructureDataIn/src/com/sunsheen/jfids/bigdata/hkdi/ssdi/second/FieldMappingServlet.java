package com.sunsheen.jfids.bigdata.hkdi.ssdi.second;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import net.sf.json.JSONArray;
import net.sf.json.JSONObject;

import org.hibernate.transform.Transformers;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.mongodb.MongoClient;
import com.sunsheen.jfids.bigdata.hkdi.ssdi.commons.MongoUtils;
import com.sunsheen.jfids.bigdata.hkdi.ssdi.commons.TableSource;
import com.sunsheen.jfids.bigdata.ssdi.second.further.SourceDataFieldParse;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.servlet.Servlet;
import com.sunsheen.jfids.util.DataBaseUtil;

import edu.emory.mathcs.backport.java.util.Arrays;
import edu.emory.mathcs.backport.java.util.Collections;

@Servlet("/data/FieldMappingServlet.svt")
public class FieldMappingServlet extends HttpServlet {

	public void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		try {
			req.setCharacterEncoding("utf-8");
			resp.setCharacterEncoding("utf-8");
			// 设置http输出格式
			resp.setContentType("text/html;charset=utf-8");
		} catch (UnsupportedEncodingException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		String intable = req.getParameter("intable");
		String source_id = req.getParameter("source_id");
		String connectionid = req.getParameter("connectionid");
		String intablename = req.getParameter("intablename");
		List<Map<String, String>> retList = null;
		List<Map<String,String>> targetList= null;
		if (source_id == null || source_id.trim().length() == 0) {
			retList = new ArrayList<>();
			List<String> sourceList = sourceList(intablename,connectionid);
			Map map;
			for(String s : sourceList) {
				map =  new HashMap<>();
				map.put("source_field", s);
				retList.add(map);
			}
				
		} else {
			targetList = SourceDataFieldParse.execute(source_id);
			List<String> sourceList = sourceList(intablename,connectionid);
			retList = dataReform(sourceList,targetList);
		}
		Map<String, Object> metaData = designMeta();
		String data = gridMapData(retList, metaData);
		PrintWriter out = null;
		try {
			out = resp.getWriter();
		} catch (IOException e) {
			// TODO Auto-generated catch block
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
				String target = dataMap.get("target_field").toLowerCase();
				if(sourceList.contains(target)){
					dataMap.put("source_field", target);
					linkList.addLast(dataMap);
				}else{
					linkList.addFirst(dataMap);
				}
			}
			return linkList;
		}
	}
	public List<String> sourceList(String intablename,
			String connectionid) {
		List<String> retList  = new ArrayList<>();
		Map<String, String> sourceMap = new HashMap<>();
		if (connectionid != null &&connectionid.trim().length()>0&& intablename != null&&intablename.trim().length()>0) {
			sourceMap = sourceData(connectionid, intablename);
		}
		for(Map.Entry<String, String> entry :sourceMap.entrySet() ){
			retList.add(entry.getKey().toLowerCase());
		}
		return retList;
	}

	private List<Map<String, String>> dataMerge(Map<String, String> target,
			Map<String, String> source) {
		LinkedList<Map<String, String>> retList = new LinkedList<>();
		Map<String, String> bufferMap = new HashMap<>();
		for (Map.Entry<String, String> entry : source.entrySet()) {
			String key = entry.getKey();
			bufferMap.put(key.toLowerCase(), key);
		}
		Map<String, String> retMap = null;
		target = sortMapByKey(target);
		for (Map.Entry<String, String> entry : target.entrySet()) {
			retMap = new HashMap<>();
			String key = entry.getKey();
			String val = entry.getValue();
			retMap.put("target_field", key);
			retMap.put("target_type", val);
			String lowerKey = key.toLowerCase();
			if (bufferMap.containsKey(lowerKey)) {
				retMap.put("source_field", bufferMap.get(lowerKey));
				retMap.put("source_type", source.get(bufferMap.get(lowerKey)));
				retList.addLast(retMap);
			} else {
				retList.addFirst(retMap);
			}
		}
		return retList;
	}

	public static Map<String, String> sortMapByKey(Map<String, String> map) {
		if (map == null || map.isEmpty()) {
			return null;
		}
		Map<String, String> sortMap = new TreeMap<String, String>(
				new Comparator<String>() {
					@Override
					public int compare(String o1, String o2) {
						return o1.compareTo(o2);
					}
				});
		sortMap.putAll(map);
		return sortMap;
	}

	private Map<String, String> sourceData(String connectionid,
			String intablename) {
		Map<String, String> retMap = new HashMap<>();
		DBSession session = DataBaseUtil.getHibernateSession();
		String sql = "	select connect_method,database_name,db_server_ip,db_server_port,db_username,db_password "
				+ "from db_config_connect where connect_id='"
				+ connectionid
				+ "'";
		Map<String, Object> dataMap = (Map<String, Object>) session
				.createSQLQuery(sql)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.uniqueResult();
		String connect_method = dataMap.get("connect_method") + "";
		String username = dataMap.get("db_username") + "";
		String password = dataMap.get("db_password") + "";
		String ip = dataMap.get("db_server_ip") + "";
		String port = dataMap.get("db_server_port") + "";
		String database = dataMap.get("database_name") + "";
		MongoUtils mongo = new MongoUtils();
		MongoClient client;
		if (connect_method.equals("Y")) {
			client = mongo.getMongoWithSasl(username, password, ip, port,
					database);
		} else {
			client = mongo.getMongo(ip, port);
		}
		retMap = mongo.getFields(mongo.getDataBase(client, database),
				intablename);
		return retMap;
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
		String[] metatitle = { "target_field", "target_type", "source_field",
				"source_type" };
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
