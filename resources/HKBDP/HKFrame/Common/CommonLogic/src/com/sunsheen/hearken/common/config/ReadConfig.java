package com.sunsheen.hearken.common.config;

import com.sunsheen.jfids.system.config.Configs;



public class ReadConfig{
	public static String getConfig(String cache_key){
		String configStr ="";
		
		if(EHCacheUtil.get(cache_key)!=null){
			System.out.println("缓存中没有");
			configStr = EHCacheUtil.get(cache_key).toString();
		}else{
			configStr = Configs.get(cache_key,String.class);
			EHCacheUtil.put(cache_key, configStr);
		}
		return configStr;
		
	}
	/*public static String getConfig(String cache_key,Class classStr){
		String configStr ="";
		
		if(EHCacheUtil.get(cache_key)!=null){
			configStr = EHCacheUtil.get(cache_key).toString();
		}else{
			configStr = Configs.get(cache_key,String.class);
			EHCacheUtil.put(cache_key, configStr);
		}
		return configStr;
		
	}*/

}
