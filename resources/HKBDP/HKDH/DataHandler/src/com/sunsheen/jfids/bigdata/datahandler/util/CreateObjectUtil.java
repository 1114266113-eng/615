package com.sunsheen.jfids.bigdata.datahandler.util;



import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CreateObjectUtil {
	
	public static List<String> getList() {
		return new ArrayList<String>();
	}
	
	public static Map<String, Object> getMap() {
		return new HashMap<String, Object>();
	}
	
	public static List<Map<String,Object>> getListMap() {
		return new ArrayList<Map<String, Object>>();
	}
	
	public static Map<String, ArrayList<Map<String,Object>>> getMapListMap() {
		return new HashMap<String, ArrayList<Map<String, Object>>>();
	}

	public static Set<String> getSet() {
		return new HashSet<String>();
	}

	/**
	 * 错误命名的方法，实际返回类型是 List<Map<String, Object>>
	 * @return 
	 */

	@Deprecated public static List<Map<String, Object>> getMapList() {
		return getListMap();
	}
	
}
