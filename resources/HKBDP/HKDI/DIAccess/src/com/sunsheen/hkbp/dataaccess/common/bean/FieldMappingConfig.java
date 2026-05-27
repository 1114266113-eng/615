package com.sunsheen.hkbp.dataaccess.common.bean;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * 字段映射信息实体
 * change - dengyuping 2017-11-20
 * @author wangbiao
 *
 */
@Entity(name = "FieldMappingConfig")
@Table(name = "in_config_fieldmapping")
public class FieldMappingConfig {
	private String in_config_fieldmapping_id;//映射id
	private String in_db_config_id;//配置id
	private String inway;//接入方式
	private String source_field;//源字段
	private String source_field_name;//源字段名称
	private String source_field_type;//源字段类型
	private String source_field_length;//源字段长度
	private String target_field;//目标字段
	private String target_field_name;//目标字段名称
	private String target_field_type;//目标字段类型
	private String target_field_length;//目标字段长度
	//private String in_config_id;//任务配置id
	
	@Id
	@Column(name = "in_config_fieldmapping_id")
	public String getIn_config_fieldmapping_id() {
		return in_config_fieldmapping_id;
	}
	public void setIn_config_fieldmapping_id(String in_config_fieldmapping_id) {
		this.in_config_fieldmapping_id = in_config_fieldmapping_id;
	}
	@Column(name = "in_db_config_id")
	public String getIn_db_config_id() {
		return in_db_config_id;
	}
	public void setIn_db_config_id(String in_db_config_id) {
		this.in_db_config_id = in_db_config_id;
	}
	@Column(name = "inway")
	public String getInway() {
		return inway;
	}
	public void setInway(String inway) {
		this.inway = inway;
	}
	@Column(name = "source_field")
	public String getSource_field() {
		return source_field;
	}
	public void setSource_field(String source_field) {
		this.source_field = source_field;
	}
	@Column(name = "source_field_name")
	public String getSource_field_name() {
		return source_field_name;
	}
	public void setSource_field_name(String source_field_name) {
		this.source_field_name = source_field_name;
	}
	@Column(name = "source_field_type")
	public String getSource_field_type() {
		return source_field_type;
	}
	public void setSource_field_type(String source_field_type) {
		this.source_field_type = source_field_type;
	}
	@Column(name = "source_field_length")
	public String getSource_field_length() {
		return source_field_length;
	}
	public void setSource_field_length(String source_field_length) {
		this.source_field_length = source_field_length;
	}
	@Column(name = "target_field")
	public String getTarget_field() {
		return target_field;
	}
	public void setTarget_field(String target_field) {
		this.target_field = target_field;
	}
	@Column(name = "target_field_name")
	public String getTarget_field_name() {
		return target_field_name;
	}
	public void setTarget_field_name(String target_field_name) {
		this.target_field_name = target_field_name;
	}
	@Column(name = "target_field_type")
	public String getTarget_field_type() {
		return target_field_type;
	}
	public void setTarget_field_type(String target_field_type) {
		this.target_field_type = target_field_type;
	}
	@Column(name = "target_field_length")
	public String getTarget_field_length() {
		return target_field_length;
	}
	public void setTarget_field_length(String target_field_length) {
		this.target_field_length = target_field_length;
	}
//	@Column(name = "in_config_id")
//	public String getIn_config_id() {
//		return in_config_id;
//	}
//	public void setIn_config_id(String in_config_id) {
//		this.in_config_id = in_config_id;
//	}
	
	
}
