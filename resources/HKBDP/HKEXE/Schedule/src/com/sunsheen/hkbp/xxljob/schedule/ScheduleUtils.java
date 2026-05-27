package com.sunsheen.hkbp.xxljob.schedule;

public class ScheduleUtils {

	public static String getBaseUrl(String host, String port, String warName) {
		return "http://" + host + ":" + port + "/" + warName + "/";
	}

	public static String getUrl(String baseurl, String page, String type) {
		return baseurl + page + "/" + type;
	}

}
