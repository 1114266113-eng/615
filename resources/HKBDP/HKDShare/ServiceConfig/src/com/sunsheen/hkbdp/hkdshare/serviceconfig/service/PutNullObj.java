package com.sunsheen.hkbdp.hkdshare.serviceconfig.service;

public class PutNullObj {
	public static String putnull(Object data){//适用于批量新增
		String result=null;
		if(data != null){
			result=data.toString();
		}
		return result;
	}
	public static String putnull2(Object data){//使用于单条新增
		String result=null;
		if(data != null){
			result="'"+data.toString()+"'";
		}
		return result;
	}
}
