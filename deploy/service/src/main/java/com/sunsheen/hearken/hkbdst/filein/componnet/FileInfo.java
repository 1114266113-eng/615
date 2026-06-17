package com.sunsheen.hearken.hkbdst.filein.componnet;

import java.io.Serializable;
import java.util.Date;

/**
 * 文件信息实体类
 */
public class FileInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 文件名
     */
    private String name;

    /**
     * 完整URL路径（已编码，可直接使用）
     */
    private String path;

    /**
     * 所在目录
     */
    private String directory;

    /**
     * 修改时间
     */
    private Date modifyTime;

    /**
     * 文件大小
     */
    private String size;

    /**
     * 是否为目录
     */
    private boolean isDirectory;

    public FileInfo() {
    }

    public FileInfo(String name, String path, String directory, Date modifyTime, String size, boolean isDirectory) {
        this.name = name;
        this.path = path;
        this.directory = directory;
        this.modifyTime = modifyTime;
        this.size = size;
        this.isDirectory = isDirectory;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getDirectory() {
        return directory;
    }

    public void setDirectory(String directory) {
        this.directory = directory;
    }

    public Date getModifyTime() {
        return modifyTime;
    }

    public void setModifyTime(Date modifyTime) {
        this.modifyTime = modifyTime;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public boolean isDirectory() {
        return isDirectory;
    }

    public boolean getIsDirectory() {
        return isDirectory;
    }

    public void setIsDirectory(boolean isDirectory) {
        this.isDirectory = isDirectory;
    }

    /**
     * 获取文件类型（扩展名）
     */
    public String getFileType() {
        if (name == null || name.isEmpty()) {
            return "";
        }
        int lastDotIndex = name.lastIndexOf('.');
        if (lastDotIndex > 0 && lastDotIndex < name.length() - 1) {
            return name.substring(lastDotIndex + 1).toLowerCase();
        }
        return "";
    }
}
