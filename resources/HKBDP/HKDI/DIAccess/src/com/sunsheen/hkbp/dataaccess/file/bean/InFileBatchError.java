package com.sunsheen.hkbp.dataaccess.file.bean;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * 错误文件批次表实体类
 * 
 * @author dengyuping
 *
 */
@Entity(name = "InFileBatchError")
@Table(name = "in_file_batch_error")
public class InFileBatchError {
	private String in_file_batch_error_id;//错误id
	private String in_file_config_id;//配置id
	private String config_name;//配置名
	private String inway;//接入方式
	private String file_name;//文件名
	private String size;//文件大小
	private String file_path;//hdfs文件地址
	private String file_pathone;//源文件地址
	private String batch_id;//批次号
	private String reason;//失败原因
	private String state;//重新接入状态
	
	@Id
	@Column(name = "in_file_batch_error_id")
	public String getIn_file_batch_error_id() {
		return in_file_batch_error_id;
	}
	public void setIn_file_batch_error_id(String in_file_batch_error_id) {
		this.in_file_batch_error_id = in_file_batch_error_id;
	}
	@Column(name = "in_file_config_id")
	public String getIn_file_config_id() {
		return in_file_config_id;
	}
	public void setIn_file_config_id(String in_file_config_id) {
		this.in_file_config_id = in_file_config_id;
	}
	@Column(name = "config_name")
	public String getConfig_name() {
		return config_name;
	}
	public void setConfig_name(String config_name) {
		this.config_name = config_name;
	}
	@Column(name = "inway")
	public String getInway() {
		return inway;
	}
	public void setInway(String inway) {
		this.inway = inway;
	}
	@Column(name = "file_name")
	public String getFile_name() {
		return file_name;
	}
	public void setFile_name(String file_name) {
		this.file_name = file_name;
	}
	@Column(name = "size")
	public String getSize() {
		return size;
	}
	public void setSize(String size) {
		this.size = size;
	}
	@Column(name = "file_path")
	public String getFile_path() {
		return file_path;
	}
	public void setFile_path(String file_path) {
		this.file_path = file_path;
	}
	@Column(name = "file_pathone")
	public String getFile_pathone() {
		return file_pathone;
	}
	public void setFile_pathone(String file_pathone) {
		this.file_pathone = file_pathone;
	}
	@Column(name = "batch_id")
	public String getBatch_id() {
		return batch_id;
	}
	public void setBatch_id(String batch_id) {
		this.batch_id = batch_id;
	}
	@Column(name = "reason")
	public String getReason() {
		return reason;
	}
	public void setReason(String reason) {
		this.reason = reason;
	}
	@Column(name = "state")
	public String getState() {
		return state;
	}
	public void setState(String state) {
		this.state = state;
	}	
}