package com.sunsheen.hearken.pm.component;

import java.util.HashMap;
import java.util.Map;

public abstract class AbstractController {
	public static final int STATUS_SUCCESS = 1;
	public static final int STATUS_FAILURE = 0;

	protected Map<String, Object> createReturnMap(int status, String message) {
		Map<String, Object> retMap = new HashMap<>();
		retMap.put("retcode", status);
		retMap.put("retmsg", message);
		return retMap;
	}
}
