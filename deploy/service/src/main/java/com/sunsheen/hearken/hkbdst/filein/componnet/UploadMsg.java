package com.sunsheen.hearken.hkbdst.filein.componnet;

import java.io.InputStream;
import java.io.Serializable;

/**
 * 文件信息实体类
 */
public class UploadMsg implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 文件名
     */
    private String ext;

    /**
     * 文件大小
     */
    private long size;
    private String path;
    /**
     * 文件流
     */
    private InputStream in;

    public UploadMsg() {
    }

    public UploadMsg(String ext, long size, InputStream in, String path) {
        this.ext = ext;
        this.size = size;
        this.path = path;
        this.in = in;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getExt() {
        return ext;
    }

    public void setExt(String ext) {
        this.ext = ext;
    }

    public long getSize() {
        return size;
    }

    public void setSize(long size) {
        this.size = size;
    }

    public InputStream getIn() {
        return in;
    }

    public void setIn(InputStream in) {
        this.in = in;
    }
}
