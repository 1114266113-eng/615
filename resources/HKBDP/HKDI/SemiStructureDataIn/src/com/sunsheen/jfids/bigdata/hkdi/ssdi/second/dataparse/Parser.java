package com.sunsheen.jfids.bigdata.hkdi.ssdi.second.dataparse;

import java.util.List;
import java.util.Map;

public interface Parser {

	List<Map<String,Object>> parse(String paths);
	
	List<String> getShema(String path);
}
