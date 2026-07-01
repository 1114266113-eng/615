package com.sunsheen.hearken.hkbdst.filein.componnet;

import java.io.Serializable;

/**
 * 文件信息实体类
 */
public class FileInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 在数据库中的id
     */
    private String file_id;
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
    private long modifyTime;

    /**
     * 文件大小
     */
    private String size;

    /**
     * 是否为目录
     */
    private boolean isDirectory;

    /**
     * 文件MD5值
     */
    private String md5;

    /**
     * 是否是第一次采集的文件
     */
    private boolean isFirstGathered = true;

    public FileInfo() {
    }

    public FileInfo(String name, String path, String directory, long modifyTime, String size, boolean isDirectory) {
        this.name = name;
        this.path = path;
        this.directory = directory;
        this.modifyTime = modifyTime;
        this.size = size;
        this.isDirectory = isDirectory;
    }

    /**
     * 获取文件MD5值
     */
    public String getMd5() {
        return md5;
    }

    /**
     * 设置文件MD5值
     */
    public void setMd5(String md5) {
        this.md5 = md5;
    }

    public void setFirstGathered(boolean isFirstGathered) {
        this.isFirstGathered = isFirstGathered;
    }

    public boolean getIsFirstGathered() {
        return isFirstGathered;
    }

    public String getFile_id() {
        return file_id;
    }

    public void setFile_id(String file_id) {
        this.file_id = file_id;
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

    public long getModifyTime() {
        return modifyTime;
    }

    public void setModifyTime(long modifyTime) {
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
