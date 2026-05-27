package com.sunsheen.jfids.control.tool;

import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

public class IndicatorTool {
	
	/**
	 * 升序排序
	 * @return
	 */
	public List<Date> sortByDate(List object){
		Collections.sort(object, new sortByDate());
		return object;
	}
}

class sortByDate implements Comparator {

	@Override
	public int compare(Object o1, Object o2) {
		Date s1 = (Date)((List)o1).get(0);
		Date s2 = (Date)((List)o2).get(0);
		//比较日期大小
		if (s1.getTime() > s2.getTime()) {
			return 1;
		}
		return -1;
	}
	
}