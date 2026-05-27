package com.sunsheen.hkbp.xxljob.schedule.api;

import com.sunsheen.hearken.common.config.ReadConfig;

public class ScheduleUtils {

	public static String getBaseUrl(String host, String port, String warName) {
		return "http://" + host + ":" + port + "/" + warName + "/";
	}

	public static String getUrl(String baseurl, String page, String type) {
		return baseurl + page + "/" + type;
	}
	public static String getUrl(String page, String type) {
		return ReadConfig.getConfig("ScheduleCenter.BaseUrl") + "/"+ page + "/" + type;
	}
}
