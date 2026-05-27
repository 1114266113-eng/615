package com.sunsheen.hkbp.dataaccess.kettle.exception;
/**
 * 接入异常类
 * @author wangbiao
 *
 */
public class AccessException extends Exception {

	private static final long serialVersionUID = 1L;

	public AccessException(String msg){
		super(msg);
	}
}
