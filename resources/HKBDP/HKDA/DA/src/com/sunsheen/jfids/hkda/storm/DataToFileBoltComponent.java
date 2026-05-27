package com.sunsheen.jfids.hkda.storm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;

public class DataToFileBoltComponent implements Component {
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private static Logger logger = Logger.getLogger(DataToFileBoltComponent.class);
	private String outPath;
	private String[] fields;

	@Override
	public Result run(Execution arg0) {
		Result result = arg0.getResult();
		List<Map<String, Object>> params = (List<Map<String, Object>>)arg0.getJob().getModel()
				.getConfig().getParams();
		for (int i = 0; i < params.size(); i++) {
			Map<String, Object> string = params.get(i);
			if("outPath".equals(string.get("key"))){
				outPath = (String) string.get("value");
			}
			if("fields".equals(string.get("key"))){
				fields = ((String) string.get("value")).split(",");
			}
			
			
		}
		result.setStatus(Boolean.valueOf(true));
		List<Map> bolts = (List<Map>) arg0.getResult().getValues().get("bolt");
		String name = (String) arg0.getResult().getValues().get("name");
		String classString = this.getClass().getName();
		if(bolts!=null&&bolts.size()>0){
			Map map = new HashMap<>();
			if(outPath.contains("hdfs")){
				DataToHDFSBolt Bolt=new DataToHDFSBolt(outPath, fields);
				map.put("object", Bolt);
			}else{
				DataToFileBolt Bolt=new DataToFileBolt(outPath, fields);
				map.put("object", Bolt);
			}
			
			map.put("name", classString.substring(classString.lastIndexOf(".")+1,classString.indexOf("$$")));
			
			map.put("previousName", name);
			bolts.add(map);
			result.getValues().put("bolt", bolts);
		}else{
			List list = new ArrayList<>();
			Map map = new HashMap<>();
			if(outPath.contains("hdfs")){
				DataToHDFSBolt Bolt=new DataToHDFSBolt(outPath, fields);
				map.put("object", Bolt);
			}else{
				DataToFileBolt Bolt=new DataToFileBolt(outPath, fields);
				map.put("object", Bolt);
			}
			map.put("name", classString.substring(classString.lastIndexOf(".")+1,classString.indexOf("$$")));
			map.put("previousName", name);
			list.add(map);
			result.getValues().put("bolt", list);
			result.getValues().put("name", classString.substring(classString.lastIndexOf(".")+1,classString.indexOf("$$")));
		}
		List classes = (List) arg0.getResult().getValues().get("classes");
		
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
