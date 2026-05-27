package com.sunsheen.jfids.hkda.storm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;

public class OracleBoltComponent implements Component {
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private static Logger logger = Logger.getLogger(OracleBolt.class);

	private String sql;
	private String username;
	private String password;
	private String ip;
	private String port;
	private String dbname;
	private String[] fields;
	@Override
	public Result run(Execution arg0) {
		Result result = arg0.getResult();
		List<Map<String, Object>> params = (List<Map<String, Object>>)arg0.getJob().getModel()
				.getConfig().getParams();
		for (int i = 0; i < params.size(); i++) {
			Map<String, Object> string = params.get(i);
			if("sql".equals(string.get("key"))){
				sql = (String) string.get("value");
			}
			if("username".equals(string.get("key"))){
				username = (String) string.get("value");
			}
			if("password".equals(string.get("key"))){
				password = (String) string.get("value");
			}
			if("ip".equals(string.get("key"))){
				ip = (String) string.get("value");
			}
			if("port".equals(string.get("key"))){
				port = (String) string.get("value");
			}
			if("dbname".equals(string.get("key"))){
				dbname = (String) string.get("value");
			}
			if("fields".equals(string.get("key"))){
				fields = ((String) string.get("value")).split(",");
			}
			
			
		}
		result.setStatus(Boolean.valueOf(true));
		List<Map> bolts = (List<Map>) arg0.getResult().getValues().get("bolt");
		String name = (String) arg0.getResult().getValues().get("name");
		if(bolts!=null&&bolts.size()>0){
			Map map = new HashMap<>();
			OracleBolt OracleBolt=new OracleBolt(sql, username, password, ip, port, dbname, fields);
			map.put("name", "OracleBolt");
			map.put("object", OracleBolt);
			map.put("previousName", name);
			bolts.add(map);
			result.getValues().put("bolt", bolts);
		}else{
			List list = new ArrayList<>();
			Map map = new HashMap<>();
			OracleBolt OracleBolt=new OracleBolt(sql, username, password, ip, port, dbname, fields);
			map.put("name", "OracleBolt");
			map.put("object", OracleBolt);
			map.put("previousName", name);
			list.add(map);
			result.getValues().put("bolt", list);
			result.getValues().put("name", "OracleBolt");
		}
		List classes = (List) arg0.getResult().getValues().get("classes");
		String classString = this.getClass().getName();
		if(classes!=null&&classes.size()>0){
			classes.add(this.getClass().getResource("").toString()+classString.substring(classString.lastIndexOf(".")+1,classString.indexOf("$$")));
			result.getValues().put("classes", classes);
		}else{
			classes = new ArrayList<>();
			classes.add(this.getClass().getResource("").toString()+classString.substring(classString.lastIndexOf(".")+1,classString.indexOf("$$")));
			result.getValues().put("classes", classes);
		}
		return result;
	}
}
