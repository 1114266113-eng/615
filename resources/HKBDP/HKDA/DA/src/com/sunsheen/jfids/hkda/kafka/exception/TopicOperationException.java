package com.sunsheen.jfids.hkda.kafka.exception;

public class TopicOperationException extends RuntimeException{

    private static final long serialVersionUID = 1L;

    public TopicOperationException(final String message, final Throwable cause) {
        super(message, cause);
    }

}
