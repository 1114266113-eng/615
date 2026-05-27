package com.sunsheen.hkbp.dataaccess.common.bean;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;

import com.sunsheen.hkbp.dataaccess.common.util.PublicVariables;

/**
 * 
 * 增量规则信息实体
 * @author wangbiao
 *
 */
@Entity(name="IncrementalRuleConfig") 
@Table(name="in_db_incremental_rule")
public class IncrementalRuleConfig {
	private String in_incremental_rule_info_id;//规则id
	private String source_field;//规则字段
	private String source_field_maxvalue;//规则字段最大值
	private String source_field_type;//规则字段类型
	private String source_field_maxvalue_previous;//上一次规则最大值
	private String in_db_config_id;//接入任务配置id
	private String incremental_sql;//增量sql的增量查询条件sql
	
	@Id
	@Column(name = "in_incremental_rule_info_id")
	public String getIn_incremental_rule_info_id() {
		return in_incremental_rule_info_id;
	}
	public void setIn_incremental_rule_info_id(String in_incremental_rule_info_id) {
		this.in_incremental_rule_info_id = in_incremental_rule_info_id;
	}
	@Column(name = "source_field")
	public String getSource_field() {
		return source_field;
	}
	public void setSource_field(String source_field) {
		this.source_field = source_field;
	}
	@Column(name = "source_field_maxvalue")
	public String getSource_field_maxvalue() {
		return source_field_maxvalue;
	}
	public void setSource_field_maxvalue(String source_field_maxvalue) {
		this.source_field_maxvalue = source_field_maxvalue;
	}
	@Column(name = "source_field_type")
	public String getSource_field_type() {
		return source_field_type;
	}
	public void setSource_field_type(String source_field_type) {
		this.source_field_type = source_field_type;
	}
	@Column(name = "source_field_maxvalue_previous")
	public String getSource_field_maxvalue_previous() {
		return source_field_maxvalue_previous;
	}
	public void setSource_field_maxvalue_previous(
			String source_field_maxvalue_previous) {
		this.source_field_maxvalue_previous = source_field_maxvalue_previous;
	}
	@Column(name = "in_db_config_id")
	public String getIn_db_config_id() {
		return in_db_config_id;
	}
	public void setIn_db_config_id(String in_db_config_id) {
		this.in_db_config_id = in_db_config_id;
	}
	@Transient
	public String getIncremental_sql() {
		return incremental_sql;
	}
	public void setIncremental_sql(String incremental_sql) {
		this.incremental_sql = incremental_sql;
	}
	
	/**
	 * 根据数据库信息生成增量字段条件语句
	 * @param db_type			数据库类型
	 * @return	string			增量条件语句
	 */
	public String toSqlCondition(String db_type) {
		String sqlCondition = " ";
		if (PublicVariables.DATABASE_TYPE_ORACLE.equals(db_type)) {
			if (PublicVariables.ORACLE_DATATYPE_NUMBER.equals(source_field_type)) {
				sqlCondition = this.source_field + "> to_number(" + this.source_field_maxvalue + ")";
			} else if (PublicVariables.ORACLE_DATATYPE_DATE.equals(source_field_type)) {
				sqlCondition = this.source_field + " > to_date('" + this.source_field_maxvalue + "','yyyy-MM-dd HH24:mi:ss')";
			}else if(PublicVariables.ORACLE_DATATYPE_TIMESTAMP.equals(source_field_type)){
				sqlCondition = this.source_field + " > to_date('" + this.source_field_maxvalue + "','yyyy-MM-dd HH24:mi:ss')";
			}
		} else if (PublicVariables.DATABASE_TYPE_MYSQL.equals(db_type)) {
			if (PublicVariables.MYSQL_DATATYPE_INTEGER.equals(source_field_type)||PublicVariables.MYSQL_DATATYPE_NUMBER.equals(source_field_type)) {
				sqlCondition = this.source_field + "> " + this.source_field_maxvalue + 0;
			} else if(PublicVariables.MYSQL_DATATYPE_INT.equals(source_field_type)){
				sqlCondition = this.source_field + "> " + this.source_field_maxvalue + 0;
			}else if (PublicVariables.MYSQL_DATATYPE_DATE.equals(source_field_type)) {
				sqlCondition = this.source_field + " > str_to_date('" + this.source_field_maxvalue + "','%Y-%m-%d %H:%i:%s')";
			}else if(PublicVariables.MYSQL_DATATYPE_TIMESTAMP.equals(source_field_type)){
				sqlCondition = this.source_field + " > str_to_date('" + this.source_field_maxvalue + "','%Y-%m-%d %H:%i:%s')";
			}
		} else if (PublicVariables.DATABASE_TYPE_SQLSERVER.equals(db_type)) {
			if (PublicVariables.SQLSERVER_DATATYPE_DATETIME.equals(source_field_type)||PublicVariables.SQLSERVER_DATATYPE_DATE.equals(source_field_type)) {
				sqlCondition = this.source_field + "> cast('" + this.source_field_maxvalue + "' as datetime)";
			}
			
		} else if (PublicVariables.DATABASE_TYPE_POSTGRESQL.equals(db_type)) {
			if(PublicVariables.POSTGRESQL_DATATYPE_DATE.equals(source_field_type)||PublicVariables.POSTGRESQL_DATATYPE_TIMESTAMP.equals(source_field_type)){
				sqlCondition = this.source_field + "> to_timestamp('"+this.source_field_maxvalue+"', 'YYYY-MM-DD HH24:MI:SS')";
			}
		}
		return sqlCondition;
	}
}
