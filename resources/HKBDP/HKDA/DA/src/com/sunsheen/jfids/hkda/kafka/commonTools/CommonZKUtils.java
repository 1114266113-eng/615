package com.sunsheen.jfids.hkda.kafka.commonTools;

import kafka.utils.ZkUtils;

import org.apache.kafka.common.security.JaasUtils;

public class CommonZKUtils {
	
	private static final String zkServer ="172.18.130.100:2181,172.18.130.101:2181,172.18.130.102:2181/kafka";
	private static final int sessionTimeOut = 3000;
	private static final int connectTimeOut = 3000;
	private static ZkUtils zk;
	
	private CommonZKUtils(){}
	
	public static ZkUtils createZk(){
		if(zk==null){
			zk =  ZkUtils.apply(zkServer, sessionTimeOut, connectTimeOut, JaasUtils.isZkSecurityEnabled());
		}
		return zk;
	}
	
	public static void close(){
		zk.close();
	}
	
}
