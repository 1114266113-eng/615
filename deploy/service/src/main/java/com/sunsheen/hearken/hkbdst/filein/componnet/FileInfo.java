package com.sunsheen.hearken.hkbdst.filein.componnet;

import java.io.InputStream;
import java.io.Serializable;
import java.util.Map;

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
    private long modifyTime;

    /**
     * 文件大小
     */
    private String size;

    /**
     * 是否为目录
     */
    private boolean isDirectory;

    //以上信息在获取文件列表的时候都需要填上

    /**
     * 是否是第一次采集的文件
     */
    private boolean isFirstGathered = true;

    /**
     * 在数据库中的id
     */
    private String file_id;
    /**
     * 数据库存的旧文件索引
     */
    private Map oldIndex;

    /**
     * 文件输入流，用于下载文件
     */
    private InputStream in;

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
     * 获取文件输入流
     */
    public InputStream getIn() {
        return in;
    }

    /**
     * 设置文件输入流
     */
    public void setIn(InputStream in) {
        this.in = in;
    }

    /**
     * 获取旧文件索引
     */
    public Map getOldIndex() {
        return oldIndex;
    }

    /**
     * 设置旧文件索引
     */
    public void setOldIndex(Map oldIndex) {
        this.oldIndex = oldIndex;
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
