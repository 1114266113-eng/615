package com.sunsheen.jfids.hkda.flow;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.apache.hadoop.hive.ql.parse.HiveParser_IdentifiersParser.booleanValue_return;
import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;

import com.sunsheen.jfids.gson.Gson;
import com.sunsheen.jfids.pm.core.ServiceContexts;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;


@Name("com.sunsheen.jfids.hkda.flow.ProcessEngineManager")
@Path("hkda")
public class ProcessEngineManager {
	
	
	@GET
	@Path("start")
	@Produces(MediaType.APPLICATION_JSON)
    public Response startFlow(@QueryParam("id") String id,@QueryParam("batchId") String batchId){
    	Map<String,Object> getMap=null;
		if(stormOrspark(id)){
			ServiceContexts.getEngine().startProcessById(id);
			getMap=new HashMap<>();
			getMap.put("batchId", "999");
		}else {
			if(batchId.equals("-1")){
				if (jarOrPy(id)){
					getMap = sendRequest(id, true);
				} else {
					getMap=sendRequest(id, false);
				}
			}else{
				getMap=getResponse(batchId);
			}
		}
    	return Response.status(200).entity(getMap).build();
    }
	
	//判断分析类型
		private boolean stormOrspark(String id){
			DBSession session = DataBaseUtil.getHibernateSession();
			String xmlPath="";
			Map<String, Object> getMap=(Map<String, Object>)session.createSQLQuery("select content from pm_process_definition where id='"+id+"'")
					.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
					.uniqueResult();
			String str = (String) getMap.get("content");
			if(str.indexOf("spoutNum")>0&&str.indexOf("spoutNum")>0&&str.indexOf("keyName")>0){
				return true;
			}
			return false;
		}
		
		private boolean jarOrPy(String id){
			DBSession session = DataBaseUtil.getHibernateSession();
			String xmlPath="";
			Map<String, Object> getMap=(Map<String, Object>)session.createSQLQuery("select content from pm_process_definition where id='"+id+"'")
					.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
					.uniqueResult();
			String str = (String) getMap.get("content");
			if(str.indexOf("graphx")>0){
				return true;
			}
			return false;
		}
	
	
	//获取xml在hdfs上的path
	private String getXmlPath(String id){
		DBSession session = DataBaseUtil.getHibernateSession();
		String xmlPath="";
		Map<String, Object> getMap=(Map<String, Object>)session.createSQLQuery("select uniquekey from pm_process_definition where id='"+id+"'")
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.uniqueResult();
		if(getMap.size()!=0){
			xmlPath=Configs.get("DAConf.XMLPath")+"/"+getMap.get("uniquekey").toString()+".xml";
		}
		return xmlPath;
	}
	
	public Map<String, Object> sendRequest(String id) {
		return sendRequest(id, false);
	}
	
	//获取livy的batchId
	public Map<String,Object> sendRequest(String id, boolean isJar) {
		String xmlPath=getXmlPath(id);
		String Components = "";
		Map<String,Object> sendMap=new HashMap<>();
		try {
			URL requestURL = new URL(Configs.get("DAConf.livyPath"));
			HttpURLConnection conn = (HttpURLConnection) requestURL
					.openConnection();
			conn.setRequestProperty("Content-Type", "application/json");
			conn.setRequestMethod("POST");
			conn.setDoOutput(true);
			conn.setDoInput(true);
			conn.setReadTimeout(5000);
			PrintWriter printWriter = new PrintWriter(conn.getOutputStream());
			Map<String, Object> map = new HashMap<String, Object>();
			
			String[] strs = null;
			if (isJar) {
				strs= new String[]{Configs.get("DAConf.hdfsHost"),xmlPath};
				map.put("file", Configs.get("DAConf.jarsPath"));
			} else {
				strs=new String[]{Configs.get("DAConf.hdfsUrl"),xmlPath};
				map.put("file", Configs.get("DAConf.pythonPath"));
			}
			
			map.put("args", strs);
			printWriter.write(new Gson().toJson(map));
			printWriter.flush();
			printWriter.close();
			BufferedReader breader = new BufferedReader(new InputStreamReader(
					conn.getInputStream()));
			String str = "";
			while (null != (str = breader.readLine())) {
				Components = Components + str;
			}
			Map<String, Object> getMap=new Gson().fromJson(Components, Map.class);
			sendMap.put("batchId",String.valueOf(Math.round((Double)getMap.get("id"))));
			sendMap.put("log", Components);
		} catch (Exception e) {
			e.printStackTrace();
			sendMap.put("batchId","-1");
			sendMap.put("log", "连接到服务器失败！");
		}
		return sendMap;
	}
	public Map<String,Object> getResponse(String batchId){
		String Components = "";
		URL requestURL;
		Map<String,Object> sendMap=new HashMap<>();
		try {
			Thread.sleep(1000);
			requestURL = new URL(Configs.get("DAConf.livyPath")+batchId);
			HttpURLConnection conn = (HttpURLConnection) requestURL
					.openConnection();
			conn.setRequestMethod("GET");
			conn.setReadTimeout(5000);
			BufferedReader breader = new BufferedReader(new InputStreamReader(
					conn.getInputStream()));
			String str = "";
			while (null != (str = breader.readLine())) {
				Components = Components + str;
			}
			Map<String, Object> getMap=new Gson().fromJson(Components, Map.class);
			String state=String.valueOf(getMap.get("state"));
			if(state.equals("running")||state.equals("starting")){
				sendMap.put("batchId",String.valueOf(Math.round((Double)getMap.get("id"))));
			}else{
				sendMap.put("batchId","0");
			}
			sendMap.put("log", Components);
		} catch (Exception e) {
			e.printStackTrace();
			sendMap.put("batchId","-1");
			sendMap.put("log", "连接到服务器失败！");
		}
		return sendMap;
	}
}
