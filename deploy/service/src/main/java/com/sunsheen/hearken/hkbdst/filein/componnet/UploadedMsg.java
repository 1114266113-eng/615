package com.sunsheen.hearken.hkbdst.filein.componnet;

import java.io.Serializable;

public class UploadedMsg implements Serializable{
    private String file_name;
    private String file_path;
    private String file_download_url;
	private String msg;
    
	public String getMsg() {
		return msg;
	}
	public void setMsg(String msg) {
		this.msg = msg;
	}
	public String getFile_name() {
		return file_name;
	}
	public void setFile_name(String file_name) {
		this.file_name = file_name;
	}
	public String getFile_path() {
		return file_path;
	}
	public void setFile_path(String file_path) {
		this.file_path = file_path;
	}
	public String getFile_download_url() {
		return file_download_url;
	}
	public void setFile_download_url(String file_download_url) {
		this.file_download_url = file_download_url;
	}
    
}
