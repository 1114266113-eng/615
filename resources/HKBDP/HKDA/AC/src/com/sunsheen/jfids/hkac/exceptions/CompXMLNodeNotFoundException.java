package com.sunsheen.jfids.hkac.exceptions;

public class CompXMLNodeNotFoundException extends RuntimeException {

	private static final long serialVersionUID = -2487281487146273430L;

	public CompXMLNodeNotFoundException(String message) {
		super(message);
	}

	public CompXMLNodeNotFoundException(String message, Throwable e) {
		super(message, e);
	}

}
