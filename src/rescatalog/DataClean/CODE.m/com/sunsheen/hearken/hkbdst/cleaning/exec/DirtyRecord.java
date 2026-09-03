package com.sunsheen.hearken.hkbdst.cleaning.exec;

import com.sunsheen.hearken.hkbdst.cleaning.model.Record;

/**
 * 脏数据记录：某条记录在某一规则上执行失败。 
 */
public class DirtyRecord {

    private final Record record;
    private final String ruleName;
    private final String message;
    private final Throwable cause;

    public DirtyRecord(Record record, String ruleName, String message, Throwable cause) {
        this.record = record;
        this.ruleName = ruleName;
        this.message = message;
        this.cause = cause;
    }

    public Record getRecord() {
        return record;
    }

    public String getRuleName() {
        return ruleName;
    }

    public String getMessage() {
        return message;
    }

    public Throwable getCause() {
        return cause;
    }

    @Override
    public String toString() {
        return String.format("DirtyRecord{rule=%s, message=%s, record=%s}", ruleName, message, record);
    }
}
