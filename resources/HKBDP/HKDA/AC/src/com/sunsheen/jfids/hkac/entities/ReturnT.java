package com.sunsheen.jfids.hkac.entities;


import java.io.Serializable;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.Scope;
import org.jboss.seam.ScopeType;

/**
 * commons return
 *
 * @param <T>
 */
@Scope(ScopeType.SESSION)
@Name("ReturnT")
public class ReturnT<T> implements Serializable {
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	public static final int SUCCESS_CODE = 200;
	public static final int FALIED_CODE = 500;
	public static final ReturnT<String> SUCCESS = new ReturnT<String>(null);
	public static final ReturnT<String> FAIL = new ReturnT<String>(FALIED_CODE, null);

	private int code;
	private String msg;

	private T data;
	public ReturnT(){}
	public ReturnT(int code, String msg) {
		this.code = code;
		this.msg = msg;
	}
	
	public ReturnT(int code, String msg,T data) {
		this.code = code;
		this.msg = msg;
		this.data = data;
	}

	public ReturnT(String msg,T data) {
		this(SUCCESS_CODE, msg, data);
	}

	public ReturnT(T data) {
		this.code = SUCCESS_CODE;
		this.data = data;
	}

	public boolean isSuccess(){
		return this.code >= 200 && this.code < 300;
	}

	public int getCode() {
		return code;
	}

	public ReturnT<T> setCode(int code) {
		this.code = code;
		return this;
	}

	public String getMsg() {
		return msg;
	}

	public ReturnT<T> setMsg(String msg) {
		this.msg = msg;
		return this;
	}

	public T getData() {
		return data;
	}

	public ReturnT<T> setData(T data) {
		this.data = data;
		return this;
	}

	@Override
	public String toString() {
		return "ReturnT [code=" + code + ", msg=" + msg + ", content=" + data + "]";
	}

}
