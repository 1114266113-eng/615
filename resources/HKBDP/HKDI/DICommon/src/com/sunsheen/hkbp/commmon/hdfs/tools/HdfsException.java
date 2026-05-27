package com.sunsheen.hkbp.commmon.hdfs.tools;

public class HdfsException extends RuntimeException{

    private static final long serialVersionUID = 1L;

    public HdfsException(final String message, final Throwable cause) {
        super(message, cause);
    }

}
