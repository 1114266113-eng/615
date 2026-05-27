package com.sunsheen.jfids.hkac.exceptions;

public class CompXMLNodeAlreadyExistsException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public CompXMLNodeAlreadyExistsException(String message) {
		super(message);
	}
	
	public CompXMLNodeAlreadyExistsException(String message, Throwable e){
		super(message, e);
	}

}
