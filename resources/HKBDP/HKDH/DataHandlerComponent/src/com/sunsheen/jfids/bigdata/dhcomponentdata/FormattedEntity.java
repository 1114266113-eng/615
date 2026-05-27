package com.sunsheen.jfids.bigdata.dhcomponentdata;

import java.io.Serializable;

/**
 * 格式化数据类
 
 * @author litao,BingYu
 *
 *
 *
 ** change :
 * 		2018-12-28 :BingYu c_1:对于特殊类型的字段（如Postgres中的Bytea类型），不能用String保存其值，故添加一个Object类型的变量保存它
 */
public class FormattedEntity implements Serializable {

	private static final long serialVersionUID = 1L;
	String type;
	String value;
	//c_1:特殊字段的特殊处理
	Object objectValue;

	public FormattedEntity(String type, String value) {
		this.type = type;
		this.value = value;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public String getValue() {
		return value;
	}

	public void setValue(String value) {
		this.value = value;
	}

	@Override
	public String toString() {
		// TODO Auto-generated method stub
		return value + "("+type + ")";
	}

	public Object getObjectValue() {
		return objectValue;
	}

	public void setObjectValue(Object objectValue) {
		this.objectValue = objectValue;
	}
}
