package com.sunsheen.jfids.hkda.kafka.exception;

public class ConsumerOperationException extends RuntimeException{
	
	 private static final long serialVersionUID = 1L;

	 public ConsumerOperationException(final String message, final Throwable cause) {
	       super(message, cause);
	 }

}
