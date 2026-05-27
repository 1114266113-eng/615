package com.sunsheen.jfids.hkda.storm;

import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;

public class KafkaSpoutComponent implements Component {

	private static Logger logger = Logger.getLogger(KafkaSpoutComponent.class);
	private String[] fields;
	private String topicName;
	private String groupName;
	private FileOutputStream out = null;
	
	@Override
	public Result run(Execution arg0) {
		logger.info("----------------run----------------------------");
		List<Map<String, Object>> params = (List<Map<String, Object>>)arg0.getJob().getModel()
				.getConfig().getParams();
		for (int i = 0; i < params.size(); i++) {
			Map<String, Object> string = params.get(i);
			if("topicName".equals(string.get("key"))){
				topicName = (String) string.get("value");
			}
			if("groupName".equals(string.get("key"))){
				groupName = (String) string.get("value");
			}
			if("fields".equals(string.get("key"))){
				fields = ((String) string.get("value")).split(",");
			}
			
		}
		KafkaSpout Spout=new KafkaSpout(topicName, groupName, fields);
		
		Result result = new Result();
		result.setStatus(Boolean.valueOf(true));
		List list = new ArrayList<>();
		String classString =this.getClass().getName();
		Map map = new HashMap<>();
		map.put("name", classString.substring(classString.lastIndexOf(".")+1,classString.indexOf("$$")));
		map.put("object", Spout);
		list.add(map);
		List classes = new ArrayList<>();
		classes.add(this.getClass().getResource("").toString()+classString.substring(classString.lastIndexOf(".")+1,classString.indexOf("$$")));
		result.getValues().put("spout", list);
		result.getValues().put("name", classString.substring(classString.lastIndexOf(".")+1,classString.indexOf("$$")));
		result.getValues().put("classes", classes);
		return result;
	}
}
