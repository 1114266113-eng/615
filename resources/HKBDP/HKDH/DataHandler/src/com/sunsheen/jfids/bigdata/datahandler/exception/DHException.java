package com.sunsheen.jfids.bigdata.datahandler.exception;

public class DHException extends Exception{
	private String message;
	public DHException(String message){
		this.message = message;
	}
	
	public String getMessage(){
		return this.message;
	}
}
