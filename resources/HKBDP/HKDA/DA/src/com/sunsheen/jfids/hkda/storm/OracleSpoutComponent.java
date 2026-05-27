package com.sunsheen.jfids.hkda.storm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;

public class OracleSpoutComponent implements Component {
	private static Logger logger = Logger.getLogger(OracleSpout.class);

	private String sql;
	private String username;
	private String ip;
	private String port;
	private String dbname;
	private String password;
	private String[] fields;

	@Override
	public Result run(Execution arg0) {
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
		Result result = new Result();
		result.setStatus(Boolean.valueOf(true));
		List list = new ArrayList<>();
		Map map = new HashMap<>();
		OracleSpout oracleSpout=new OracleSpout(sql, username, password, ip, port, dbname, fields);
		map.put("name", "oracleSpout");
		map.put("object", oracleSpout);
		list.add(map);
		List classes = new ArrayList<>();
		String classString =this.getClass().getName();
		classes.add(this.getClass().getResource("").toString()+classString.substring(classString.lastIndexOf(".")+1,classString.indexOf("$$")));
		result.getValues().put("spout", list);
		result.getValues().put("name", "oracleSpout");
		result.getValues().put("classes", classes);
		return result;
	}

}
