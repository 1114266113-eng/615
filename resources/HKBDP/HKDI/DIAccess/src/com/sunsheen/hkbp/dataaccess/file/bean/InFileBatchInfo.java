package com.sunsheen.hkbp.dataaccess.file.bean;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;


/**
 *  文件接入信息实体类
 * @author dengyuping
 *
 */
@Entity(name = "InFileBatchInfo")
@Table(name = "in_file_batch_info")
public class InFileBatchInfo {
	private String in_file_batch_id;//批次id
	private String in_file_config_id;//配置id
	private String inway;//接入方式
	private String file_name;//文件名
	private String size;//文件大小
	private String file_path;//hdfs文件地址
	private String file_pathone;//源文件地址
	private String batch;//批次号
	private String target_connect_id;//目标数据库连接id
	private String target_table_name;//目标数据库表名称
	private String dataclassid;//资料集id
	private String dataclassname;//资料集名称
	private String state;//上传hdfs状态
	
	@Id
	@Column(name="in_file_batch_id")
	public String getIn_file_batch_id() {
		return in_file_batch_id;
	}
	public void setIn_file_batch_id(String in_file_batch_id) {
		this.in_file_batch_id = in_file_batch_id;
	}
	@Column(name="in_file_config_id")
	public String getIn_file_config_id() {
		return in_file_config_id;
	}
	public void setIn_file_config_id(String in_file_config_id) {
		this.in_file_config_id = in_file_config_id;
	}
	@Column(name="inway")
	public String getInway() {
		return inway;
	}
	public void setInway(String inway) {
		this.inway = inway;
	}
	@Column(name="file_name")
	public String getFile_name() {
		return file_name;
	}
	public void setFile_name(String file_name) {
		this.file_name = file_name;
	}
	@Column(name="size")
	public String getSize() {
		return size;
	}
	public void setSize(String size) {
		this.size = size;
	}
	@Column(name="file_path")
	public String getFile_path() {
		return file_path;
	}
	public void setFile_path(String file_path) {
		this.file_path = file_path;
	}
	@Column(name="file_pathone")
	public String getFile_pathone() {
		return file_pathone;
	}
	public void setFile_pathone(String file_pathone) {
		this.file_pathone = file_pathone;
	}
	@Column(name="batch")
	public String getBatch() {
		return batch;
	}
	public void setBatch(String batch) {
		this.batch = batch;
	}
	@Column(name="target_connect_id")
	public String getTarget_connect_id() {
		return target_connect_id;
	}
	public void setTarget_connect_id(String target_connect_id) {
		this.target_connect_id = target_connect_id;
	}
	@Column(name="target_table_name")
	public String getTarget_table_name() {
		return target_table_name;
	}
	public void setTarget_table_name(String target_table_name) {
		this.target_table_name = target_table_name;
	}
	@Column(name="dataclassid")
	public String getDataclassid() {
		return dataclassid;
	}
	public void setDataclassid(String dataclassid) {
		this.dataclassid = dataclassid;
	}
	@Column(name="dataclassname")
	public String getDataclassname() {
		return dataclassname;
	}
	public void setDataclassname(String dataclassname) {
		this.dataclassname = dataclassname;
	}
	@Column(name="state")
	public String getState() {
		return state;
	}
	public void setState(String state) {
		this.state = state;
	}
}
