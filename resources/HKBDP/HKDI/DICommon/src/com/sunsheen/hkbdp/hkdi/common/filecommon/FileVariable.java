package com.sunsheen.hkbdp.hkdi.common.filecommon;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import org.dom4j.Document;
import org.dom4j.Element;
import org.dom4j.io.SAXReader;

public class FileVariable {
	private List<Map<String,Object>> listmap=new ArrayList<Map<String,Object>>();
	private Map<String,Object> map=new HashMap<String,Object>();
	
	
	public List parsingXmlFile(File xmlFile,List fieldMappingList){
		listmap.clear();
		map.clear();
		
		initVariable(fieldMappingList);
		try {
			SAXReader reader = new SAXReader();
			Document doc = null;
			doc = reader.read(xmlFile);
			Element root = doc.getRootElement();
			getAllValue(root);
			
		}catch(Exception e){
			e.printStackTrace();
		}
		return listmap;
	}
	
	public void initVariable(List fieldMappingList){
		for(int i = 0;i<fieldMappingList.size();i++){
			Map<String,Object> mapTemp = new HashMap<String,Object>();
			String path = ((Map)fieldMappingList.get(i)).get("location").toString();
			mapTemp.put("source_field", ((Map)fieldMappingList.get(i)).get("source_field"));
			mapTemp.put("path", path);
			mapTemp.put("target_field", ((Map)fieldMappingList.get(i)).get("target_field"));
			mapTemp.put("familyName", ((Map)fieldMappingList.get(i)).get("target_field_type"));
			map.put(((Map)fieldMappingList.get(i)).get("source_field").toString()+path, mapTemp);
		}
	}
	public static void main(String args[]){
		
		File XMLFile = new File("C:\\Users\\51052\\Desktop\\ftpXmq1Nj46MBb7J8r9HSA3MdR96L6jxZ9Z.xml");
		Map<String,Object> map1 = new HashMap<String,Object>();
		//map1.put("source_field", "string");
		//map1.put("location", "/ArrayOfString");
		map1.put("source_field", "id");
		map1.put("location", "/job/job-log-table/field");
		map1.put("target_field", "s_string");
		map1.put("familyName", "familyName");
		
		Map<String,Object> map2 = new HashMap<String,Object>();
		//map1.put("source_field", "string");
		//map1.put("location", "/ArrayOfString");
		map2.put("source_field", "id");
		map2.put("location", "/job/channel-log-table/field");
		map2.put("target_field", "s_string");
		map2.put("familyName", "familyName");
		List l = new ArrayList();
		l.add(map1);
		l.add(map2);
		FileVariable t1 = new FileVariable();
		System.out.println(t1.parsingXmlFile(XMLFile,l));
		//map1.put("source", value)
		
		
	}
	
	public void getAllValue(Element els) throws Exception{
		List<Element> children = els.elements();
		Map<String,Object> m=null;
		for (Element child : children) {
		    if(child.elements().size()>0){
		    	getAllValue(child);
		    	continue;
		    }
		    String uuid = UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32);
			for(String key:map.keySet()){
				String childPartentPath = formatPath(child.getParent().getPath());
				System.out.println(childPartentPath);
			    if(key.equals(child.getName()+childPartentPath)&&((Map)(map.get(key))).get("path").equals(childPartentPath)){
			    	if(child.elements().size()==0){
			    		m=new HashMap<String,Object>();
			    		//m.put(key, child.getText());
			    		m.put("rowKey", uuid);//rowKey
			    		m.put("familyName", ((Map)(map.get(key))).get("familyName"));//列蔟
			    		m.put("qualifier", ((Map)(map.get(key))).get("target_field"));//列名
			    		m.put("value", child.getText());//列值
			    		m.put("path", childPartentPath);
			    		m.put("key", key);
			    		listmap.add(m);
			    	}
			    }
			}
		}
	}
	
	/**
	 * 当xml元素有属性时，处理parent的path
	 * @param pathString
	 * @return
	 */
	public String formatPath(String pathString){
		if(pathString.indexOf("]")!=-1){
			//清楚特殊字符
			String regEx="[`~!@#$%^&*()+=|{}':;',\\[\\].<>?~！@#￥%……&*（）——+|{}【】‘；：”“’。，、？]"; 
			Pattern p = Pattern.compile(regEx); 
			return p.matcher(pathString).replaceAll("").replaceAll("name", "").trim();
		}
		return pathString;
	}
}
