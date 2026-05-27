package com.sunsheen.hearken.common.logic.log;

import java.io.Serializable;
import java.util.Date;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.Id;
import javax.persistence.Table;
import org.hibernate.annotations.GenericGenerator;
import org.jboss.seam.ScopeType;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.Scope;

@Entity
@Scope(ScopeType.SESSION)
@Name("T_HANDLE")
@Table(name = "T_HANDLE")
public class TsLog implements Serializable {
	/**
	 * 
	 */
	private static final long serialVersionUID = -6779110873671501373L;
	private String handle_id;
	private String handle_type;
	private String handle_name;
	private String handler_id;
	private String handler_name;
	private Date handle_time;
	private String handle_target;
	private String describes;
	private String memo;
	private String marjoy_key;
	private String status;

	public void setHandle_id(String paramString) {
		this.handle_id = paramString;
	}

	@Column(insertable = true, updatable = true)
	@Id
	@GenericGenerator(name = "generator", strategy = "uuid")
	@GeneratedValue(generator = "generator")
	public String getHandle_id() {
		return this.handle_id;
	}

	public void setHandle_type(String paramString) {
		this.handle_type = paramString;
	}

	@Column(insertable = true, updatable = true)
	public String getHandle_type() {
		return this.handle_type;
	}

	public void setHandle_name(String paramString) {
		this.handle_name = paramString;
	}

	@Column(insertable = true, updatable = true)
	public String getHandle_name() {
		return this.handle_name;
	}

	public void setHandler_id(String paramString) {
		this.handler_id = paramString;
	}

	@Column(insertable = true, updatable = true)
	public String getHandler_id() {
		return this.handler_id;
	}

	public void setHandler_name(String paramString) {
		this.handler_name = paramString;
	}

	@Column(insertable = true, updatable = true)
	public String getHandler_name() {
		return this.handler_name;
	}

	public void setHandle_time(Date paramDate) {
		this.handle_time = paramDate;
	}

	@Column(insertable = true, updatable = true)
	public Date getHandle_time() {
		return this.handle_time;
	}

	public void setHandle_target(String paramString) {
		this.handle_target = paramString;
	}

	@Column(insertable = true, updatable = true)
	public String getHandle_target() {
		return this.handle_target;
	}

	public void setDescribes(String paramString) {
		this.describes = paramString;
	}

	@Column(insertable = true, updatable = true)
	public String getDescribes() {
		return this.describes;
	}

	public void setMemo(String paramString) {
		this.memo = paramString;
	}

	@Column(insertable = true, updatable = true)
	public String getMemo() {
		return this.memo;
	}

	public void setMarjoy_key(String paramString) {
		this.marjoy_key = paramString;
	}

	@Column(insertable = true, updatable = true)
	public String getMarjoy_key() {
		return this.marjoy_key;
	}

	public void setStatus(String paramString) {
		this.status = paramString;
	}

	@Column(insertable = true, updatable = true)
	public String getStatus() {
		return this.status;
	}
}
