package com.sunsheen.hearken.hkbdst.filein.componnet;

import java.io.InputStream;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 文件信息实体类
 */
public class FileTransferInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    List<FileInfo> fileInfoList;

    String in_file_config_name;

    String rescatalog_id;

    String in_file_config_id;

    public String getIn_file_config_name() {
        return in_file_config_name;
    }

    public void setIn_file_config_name(String in_file_config_name) {
        this.in_file_config_name = in_file_config_name;
    }

    public String getRescatalog_id() {
        return rescatalog_id;
    }

    public void setRescatalog_id(String rescatalog_id) {
        this.rescatalog_id = rescatalog_id;
    }

    public String getIn_file_config_id() {
        return in_file_config_id;
    }

    public void setIn_file_config_id(String in_file_config_id) {
        this.in_file_config_id = in_file_config_id;
    }

    public List<FileInfo> getFileInfoList() {
        return fileInfoList;
    }

    public void setFileInfoList(List<FileInfo> fileInfoList) {
        this.fileInfoList = fileInfoList;
    }
    
}
