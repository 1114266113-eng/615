package com.sunsheen.jfids.bigdata.hkdi.ssdi.second.dataparse;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.Element;
import org.dom4j.io.SAXReader;

import com.sunsheen.jfids.bigdata.hkdi.ssdi.commons.DBUtils;

public class XmlParser implements Parser {
	
	
	public List<Map<String, Object>> parse(String path) {
		List<Map<String, Object>> retList = new ArrayList<>();
		SAXReader reader = new SAXReader();
		File file = new File(path);
		Document document;
		Map<String,Object> dataMap=null;
		try {
			document = reader.read(file);
			Element root = document.getRootElement();// 得到根节点
			for (Iterator<Element> it = root.elementIterator(); it.hasNext();) {
				Element element  = it.next();
				dataMap = new HashMap<>();
				for (Iterator<Element> row = element.elementIterator(); row.hasNext();) {
					Element rowElement = row.next();
//					System.out.println(rowElement.getName()+"-"+rowElement.getText());
					dataMap.put(rowElement.getName(), rowElement.getText());
				}
				retList.add(dataMap);
			}
		} catch (DocumentException e) {
			e.printStackTrace();
		}
		file.delete();
		return retList;
	}

	@Override
	public List<String> getShema(String path) {
		List<String> retList = new ArrayList<>();
		SAXReader saxReader = new SAXReader(); 
		File file = new File(path);
		Document document = null;
		try {
			document = saxReader.read(file);
			String xpath ="/*[1]/*[1]/*";
			List<Element> composites = document.selectNodes(xpath);
			for(Element e : composites){
				retList.add(e.getName().toUpperCase());
			}
		} catch (DocumentException e) {
			e.printStackTrace();
		}
		return retList;
	}
	 
}
