package com.sunsheen.hkbp.commmon.hdfs.tools;

import com.sunsheen.jfids.system.config.Configs;

public interface ContantsHdfs {
	   //String root = "hdfs://172.18.130.100:8020";
		String root = Configs.get("DataInConfigs.ContantsHdfs");
}
