package com.sunsheen.gbd.common.debug;

/**
 * 调试类
 * @filename:
 * @filedescription:
 * @copyright:版权所有(C)2013-2050
 * @company:
 * @summary:
 * @othersummary:
 * @finisheddate:
 * @modifyrecords:
 * @version:1.0.0
 * @date:wugz/Dec 27, 2013
 */
public final class Debug {
	private static java.text.SimpleDateFormat fmt=new java.text.SimpleDateFormat("yyyy-MM-dd H:m:s,SSS");

	/**
	 * 格式化打印指定信息
	 * @param clazz 所在类
	 * @param type 信息类型(INFO,WARN,ERROR)
	 * @param info 信息
	 */
	private static void print(Class<?> clazz,String type,Object info){
		System.out.println("["+fmt.format(new java.util.Date())+"]"+((null!=clazz) ? "["+clazz.getName()+"]" : "")+"["+type+"]"+info);
	}

	/**
	 * 打印调试信息
	 * @param clazz 所在类
	 * @param info 信息
	 */
	public static void info(Class<?> clazz,Object info){
		print(clazz,"INFO",info);
	}

	/**
	 * 打印警告信息
	 * @param clazz 所在类
	 * @param info 信息
	 */
	public static void warn(Class<?> clazz,Object info){
		print(clazz,"WARN",info);
	}

	/**
	 * 打印错误信息
	 * @param clazz 所在类
	 * @param info 信息
	 */
	public static void error(Class<?> clazz,Object info){
		print(clazz,"ERROR",info);
	}
}