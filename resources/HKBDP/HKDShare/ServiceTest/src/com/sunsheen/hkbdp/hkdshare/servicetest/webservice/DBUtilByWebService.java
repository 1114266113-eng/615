package com.sunsheen.hkbdp.hkdshare.servicetest.webservice;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.sf.json.JSONObject;

import org.hibernate.Query;
import org.hibernate.transform.Transformers;

import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.log.DBLogUtil;
import com.sunsheen.jfids.bigdata.greenplum.GPUtil;
import com.sunsheen.jfids.bigplus.store.client.HDFSStoreClient;
import com.sunsheen.jfids.bigplus.store.client.IStoreClient;
import com.sunsheen.jfids.bigplus.store.path.IStorePath;
import com.sunsheen.jfids.bigplus.store.path.StorePathUtils;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class DBUtilByWebService {
	//静态变量（结果）
	public static Map result=new HashMap();
	//执行Sql
	public DBUtilByWebService(Map map){
		if(map.get("mode")!=null&&!map.get("mode").equals("")){
			excuteIUD(map);
		}else if(map.get("handle")!=null && !map.get("handle").equals("")){
			excuteHandle(map);
		}else{
			excuteSql(map);
		}
	}
	public static Map excuteSql(Map map){
		DBSession ss=DataBaseUtil.getHibernateSession("JRK");
		result.put("returnCode", "0");
		result.put("returnMsg", "操作成功!");
		ArrayList<LinkedHashMap <String, Object>> list = new ArrayList<LinkedHashMap <String, Object>>();
		//java.sql.Connection conn = ss.connection();//获取jdbc连接
		java.sql.Connection conn = GPUtil.getConn().getContent();
		Statement stmt = null;
	    ResultSet rs = null;
//		List list = null;
		SimpleDateFormat sdf=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//			list=(ArrayList<LinkedHashMap<String, Object>>) ss.createSQLQuery(map.get("sql").toString()).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		try{
			stmt = conn.createStatement();
			rs = stmt.executeQuery(map.get("sql").toString());
			ResultSetMetaData rsmd = rs.getMetaData();
			while(rs.next()){
				LinkedHashMap map2 = new LinkedHashMap();//每循环一次/实例化一个Map。
			    for(int i=1; i<=rsmd.getColumnCount(); i++)
			    {     
			     map2.put(rsmd.getColumnName(i), rs.getObject(rsmd.getColumnName(i)));
			    }
			    list.add(map2);//将MAP添加到ArrayList中.
			}
			if(list.size()==0){
				map.put("state", "11");
				result.put("returnCode", "-1");
				result.put("returnMsg", "Query success ,But no records in database!");
			}
		}catch(Exception e){
			e.printStackTrace();
			map.put("state", "00");
			result.put("returnCode", "-7001");
			result.put("returnMsg", e.getMessage()+"[造成原因："+e.getCause()+"]");
		}
		finally{
			try{
				if(!conn.isClosed())//如果接连未关闭
			    { 
			     rs.close();
			     stmt.close();
			     conn.close();
			    }
			 }catch (Exception e) {
			    e.printStackTrace();
			 }
		}
		long endTime = System.currentTimeMillis();//执行SQL结束时间
	    float seconds = (endTime - Long.valueOf(map.get("startTime").toString())) / 1000F;//执行SQL耗时，单位为秒
	   	map.put("all_time", seconds);
		double sz=Double.parseDouble(list.toString().getBytes().length+"")/1024.0 ;
		BigDecimal bd = new BigDecimal(sz);
		bd = bd.setScale(3,BigDecimal.ROUND_HALF_UP);
		map.put("data_amount", bd);
		map.put("data_count", list.size());
		map.put("state", "11");
		result.put("rowCount", list.size());
		Date endDate = new Date();
		System.out.println("结束时间:"+sdf.format(endDate));
		try {
			Date startDate=sdf.parse(map.get("startDate").toString());
			result.put("requestTime", sdf.format(startDate));
		} catch (Exception e) {
			// TODO: handle exception
		}
		result.put("responseTime", sdf.format(endDate));
		result.put("takeTime", seconds);
		Map maplog = getLogData(map);
		DBLogUtil savelogs = new DBLogUtil(maplog);
		savelogs.send();
//		DBLogUtil.insertLog(maplog);
		result.put("DS",list);
		return result;
	}
	//执行新增、修改、删除数据
	public static Map excuteIUD(Map map){
		DBSession ss=DataBaseUtil.getHibernateSession("JRK");
		result.put("returnCode", "0");
		result.put("returnMsg", "操作成功!");
		try{
			Query query=ss.createSQLQuery(map.get("sql").toString());
			Map dataMap=(Map)JSONObject.fromObject(map.get("formData"));
			if(map.get("mode").equals("update")){
				dataMap.remove("uuid");
			}
			for(Object key:dataMap.keySet()){
				query.setString((key+"").toUpperCase(), dataMap.get(key)+"");
			}
			int i=query.executeUpdate();
			ss.commit();
			if(i<=0){
				result.put("returnCode", "-3001");
				result.put("returnMsg", "操作失败!");
				ss.rollback();
			}
		}catch(Exception e){
			e.printStackTrace();
			result.put("returnCode", "-7001");
			result.put("returnMsg", "操作出现异常,造成原因【"+e.getCause()+"】");
			ss.rollback();
		}
		return result;
	}
	//执行HDFS操作
	public static Map excuteHandle(Map map){
		result.put("returnCode", "0");
		result.put("returnMsg", "操作成功!");
		return result;
	}
	//拼装日志数据
	public static Map getLogData(Map data){
		Map retData=new HashMap();
	    retData.put("service_log_id", UUID.randomUUID().toString().replaceAll("-", ""));
	    retData.put("service_id", data.get("sid"));
	    retData.put("dataclassid", data.get("cid"));
	    retData.put("userid", data.get("uid"));
	    retData.put("userip", data.get("userip"));
	    if(data.get("all_time")==null || "".equals(data.get("all_time"))){
	    	 retData.put("all_time", 0);
	    }
	    else{
	    	 retData.put("all_time", data.get("all_time"));
	    }
	    if(data.get("data_amount")==null || "".equals(data.get("data_amount"))){
	    	 retData.put("data_amount", 0);
	    }
	    else{
	    	 retData.put("data_amount", data.get("data_amount"));
	    }
	    if(data.get("data_count")==null || "".equals(data.get("data_count"))){
	    	 retData.put("data_count", 0);
	    }
	    else{
	    	 retData.put("data_count", data.get("data_count"));
	    }
	    retData.put("state", data.get("state"));
	    if(data.get("isTest").equals("T")){
	    	retData.put("useway", "测试");
	    }else{
	    	retData.put("useway", "调用");
	    }
	    Map m=new HashMap();
	   for(Object key:data.keySet()){
		   m.put(key, data.get(key));
	   }
	   m.remove("itemcodes");
	   m.remove("keys");
	   m.remove("url");
	   m.remove("sql");
	   m.remove("elements2");
	   m.remove("isTest");
	   m.remove("pwd");
	   retData.put("call_param", m);
	   return retData;
	}
}
