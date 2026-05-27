package com.sunsheen.jfids.hkac.exceptions;

public class CompXMLFileException extends RuntimeException {
	

	private static final long serialVersionUID = 1L;

	public CompXMLFileException(String message) {
		super(message);
	}
	
	public CompXMLFileException(String message, Throwable e){
		super(message, e);
	}
}
