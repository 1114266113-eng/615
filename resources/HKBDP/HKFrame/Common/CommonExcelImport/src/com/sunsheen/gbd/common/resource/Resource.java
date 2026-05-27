package com.sunsheen.gbd.common.resource;

import java.util.UUID;


/**
 * 资源
 * @filename:
 * @filedescription:
 * @copyright:版权所有(C)2009-2050
 * @company:成都淞幸科技有限责任公司
 * @summary:
 * @othersummary:
 * @finisheddate:
 * @modifyrecords:
 * @version:1.0.0
 * @date:wugz/2015-3-3
 */
 
public final class Resource {
	public static class charset {
		public final static String utf_8="utf-8";
	}

	/**
	 * 随机32位uuid
	 * @return 32位uuid
	 */
	public static String uuid(){
		String uid=UUID.randomUUID().toString();
		return uid.replaceAll("-","");
	}

	/**
	 * 获得时间long型字串
	 * @return
	 */
	public static String getResourceTime(){
		return String.valueOf(System.currentTimeMillis());
	}

	/**
	 * 获得时间timestamp型字串
	 * @return
	 */
	public static String getResourceTimestamp(){
		java.text.SimpleDateFormat format=new java.text.SimpleDateFormat("yyyyMMddHHmmssSSS");
		return format.format(new java.sql.Timestamp(System.currentTimeMillis()));
	}

	public static void main(String[] args){
		System.out.println(Resource.getResourceTime());
		System.out.println(Resource.getResourceTimestamp());
	}
}
