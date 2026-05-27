package com.sunsheen.hkbdp.hkdi.hdfs;

import org.apache.hadoop.fs.Path;
import org.apache.hadoop.fs.PathFilter;

/**
 * 正则路径过滤器
 *
 */
public class RegexAcceptPathFilter implements PathFilter{

	private final String regex;
	
	public RegexAcceptPathFilter(String regex) {
		this.regex = regex;
	}
	
	@Override
	public boolean accept(Path path) {
		boolean flag = path.toString().matches(regex);
		return flag;
	}

}
