package com.sunsheen.hearken.common.var;

import java.io.Serializable;
import java.util.Map;

import org.springframework.cglib.beans.BeanMap;

import com.google.common.collect.Maps;
/**
 * 通用返回信息类
 * 1、成功返回码：ReturnMsg.SUCCESS_CODE
 * 2、失败返回码：ReturnMsg.FAIL_CODE
 * 3、成功返回信息：new ReturnMsg("成功信息"),new ReturnMsg(ReturnMsg.SUCCESS_CODE,"成功信息")，ReturnMsg.SUCCESS
 * 4、失败返回信息：new ReturnMsg(ReturnMsg.FAIL_CODE,"失败信息"),ReturnMsg.FAIL
 * @author wangbiao
 *
 * @param <T>
 */
public class ReturnMsg<T> implements Serializable {
	private static final long serialVersionUID = 7281545097700961475L;
	public static final int SUCCESS_CODE = 200;
	public static final int FAIL_CODE = 500;
	public static final ReturnMsg<String> SUCCESS = new ReturnMsg<String>(null);
	public static final ReturnMsg<String> FAIL = new ReturnMsg<String>(FAIL_CODE, null);
	
	private int code;
	private String msg;
	private T content;

	public ReturnMsg(){}
	public ReturnMsg(int code, String msg) {
		this.code = code;
		this.msg = msg;
	}
	public ReturnMsg(T content) {
		this.code = SUCCESS_CODE;
		this.content = content;
	}
	
	public int getCode() {
		return code;
	}
	public void setCode(int code) {
		this.code = code;
	}
	public String getMsg() {
		return msg;
	}
	public void setMsg(String msg) {
		this.msg = msg;
	}

	@Override
	public String toString() {
		return "ReturnT [code=" + code + ", msg=" + msg + "]";
	}
	
	/** 
	 * 将对象装换为map 
	 * @param bean 
	 * @return 
	 */  
	public static <T> Map<String, Object> beanToMap(T bean) {  
	    Map<String, Object> map = Maps.newHashMap();  
	    if (bean != null) {  
	        BeanMap beanMap = BeanMap.create(bean);  
	        for (Object key : beanMap.keySet()) {  
	            map.put(key+"", beanMap.get(key));  
	        }             
	    }  
	    return map;  
	}  
}
