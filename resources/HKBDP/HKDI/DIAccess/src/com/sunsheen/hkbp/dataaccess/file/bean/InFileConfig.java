package com.sunsheen.hkbp.dataaccess.file.bean;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;

import com.sunsheen.hkbp.dataaccess.common.util.PublicVariables;

/**
 *  文件接入配置实体类
 * @author dengyuping
 *
 */
@Entity(name = "InFileConfig")
@Table(name = "in_file_config")
public class InFileConfig {
	private String in_file_config_id;//配置id
	private String in_file_config_name;//配置名称
	private String inway;//接入方式
	private String username;//用户名
	private String passwd;//密码
	private String server_ip;//服务器地址
	private String file_path;//ftp文件路径
	private String target_connect_id;//目标数据库连接id
	private String target_table_name;//目标数据库表名
	private String dataclassid;//资料集id
	private String dataclassname;//资料集名称
	private String filename_rule;//有效文件名格式
	private String is_contain_sub_directory;//是否包含子目录
	private String sub_directory_filename_rule;//子目录文件名格式
	private String incremental;//是否增量
	private String lase_file_updated_date;//最大文件修改时间
	private String is_del;//是否删除源文件
	private String is_analysis;//是否解析
	
	@Id
	@Column(name = "in_file_config_id")
	public String getIn_file_config_id() {
		return in_file_config_id;
	}
	public void setIn_file_config_id(String in_file_config_id) {
		this.in_file_config_id = in_file_config_id;
	}
	@Column(name = "in_file_config_name")
	public String getIn_file_config_name() {
		return in_file_config_name;
	}
	public void setIn_file_config_name(String in_file_config_name) {
		this.in_file_config_name = in_file_config_name;
	}
	@Column(name = "inway")
	public String getInway() {
		return inway;
	}
	public void setInway(String inway) {
		this.inway = inway;
	}
	@Column(name = "file_path")
	public String getFile_path() {
		return file_path;
	}
	public void setFile_path(String file_path) {
		this.file_path = file_path;
	}
	@Column(name = "username")
	public String getUsername() {
		return username;
	}
	public void setUsername(String username) {
		this.username = username;
	}
	@Column(name = "passwd")
	public String getPasswd() {
		return passwd;
	}
	public void setPasswd(String passwd) {
		this.passwd = passwd;
	}
	@Column(name = "server_ip")
	public String getServer_ip() {
		return server_ip;
	}
	public void setServer_ip(String server_ip) {
		this.server_ip = server_ip;
	}
	@Column(name = "target_connect_id")
	public String getTarget_connect_id() {
		return target_connect_id;
	}
	public void setTarget_connect_id(String target_connect_id) {
		this.target_connect_id = target_connect_id;
	}
	@Column(name = "target_table_name")
	public String getTarget_table_name() {
		return target_table_name;
	}
	public void setTarget_table_name(String target_table_name) {
		this.target_table_name = target_table_name;
	}
	@Column(name = "dataclassid")
	public String getDataclassid() {
		return dataclassid;
	}
	public void setDataclassid(String dataclassid) {
		this.dataclassid = dataclassid;
	}
	@Column(name = "dataclassname")
	public String getDataclassname() {
		return dataclassname;
	}
	public void setDataclassname(String dataclassname) {
		this.dataclassname = dataclassname;
	}
	@Column(name = "filename_rule")
	public String getFilename_rule() {
		return filename_rule;
	}
	public void setFilename_rule(String filename_rule) {
		this.filename_rule = filename_rule;
	}
	@Column(name = "is_contain_sub_directory")
	public String getIs_contain_sub_directory() {
		return is_contain_sub_directory;
	}
	public void setIs_contain_sub_directory(String is_contain_sub_directory) {
		this.is_contain_sub_directory = is_contain_sub_directory;
	}
	@Column(name = "sub_directory_filename_rule")
	public String getSub_directory_filename_rule() {
		return sub_directory_filename_rule;
	}
	public void setSub_directory_filename_rule(String sub_directory_filename_rule) {
		this.sub_directory_filename_rule = sub_directory_filename_rule;
	}
	@Column(name = "incremental")
	public String getIncremental() {
		return incremental;
	}
	public void setIncremental(String incremental) {
		this.incremental = incremental;
	}
	@Column(name = "lase_file_updated_date")
	public String getLase_file_updated_date() {
		return lase_file_updated_date;
	}
	public void setLase_file_updated_date(String lase_file_updated_date) {
		this.lase_file_updated_date = lase_file_updated_date;
	}
	@Column(name = "is_del")
	public String getIs_del() {
		return is_del;
	}
	public void setIs_del(String is_del) {
		this.is_del = is_del;
	}
	@Column(name = "is_analysis")
	public String getIs_analysis() {
		return is_analysis;
	}
	public void setIs_analysis(String is_analysis) {
		this.is_analysis = is_analysis;
	}
	
	//-----------------------------------
	private String startTime;
	@Transient
	public String getStartTime(){
		return this.startTime;
	}
	public void setStartTime(String startTime){
		this.startTime = startTime;
	}
	
	private String batch;
	@Transient
	public String getBatch(){
		return this.batch;
	}
	public void setBatch(String batch){
		this.batch = batch;
	}
	
	private String outputPath;
	@Transient
	public String getOutputPath(){
		return this.outputPath;
	}
	public void setOutputPath(String outputPath){
		this.outputPath = outputPath;
	}
	//------------------------------
	public void initConfig(){
		setStartTime(PublicVariables.getSystemTime("yyyy-MM-dd HH:mm:ss"));
	}
}
