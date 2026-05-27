package com.sunsheen.jfids.bigdata.hkdi.ssdi.second;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.sunsheen.jfids.bigdata.hkdi.ssdi.commons.TableSource;

public class TableSourceController {
	
	private static List<String> initSource;
	
	static{
		init();
	}
	
	private synchronized static void init(){
		if(initSource==null){
			initSource = TableSource.source();
		}
	}
	
	public static List<Map<String,String>> filter(String keys){
		 List<String> operateList = initSource;
		 List<Map<String,String>> retList = new ArrayList<>();
		 Map<String,String> retMap ;
		 int index=0;
		 for(String s : operateList){
			 if(s.indexOf(keys)!=-1){
				retMap = new HashMap<>();
				retMap.put("code", index+++"");
				retMap.put("text", s);
				retList.add(retMap);
			 }
		 }
		 return retList;
	}
	

}
