package com.sunsheen.hearken.hkbdst.filein.componnet;

import java.io.Serializable;
import java.util.Date;

public class BdstInFileConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 配置ID（主键） */
    private String in_file_config_id;

    /** 资料集ID */
    private String rescatalog_id;

    /** 配置名称 */
    private String in_file_config_name;

    /** 接入方式 */
    private String inway;

    /** 用户名 */
    private String username;

    /** 密码 */
    private String passwd;

    /** 服务地址IP */
    private String server_ip;

    /** 来源文件路径 */
    private String source_file_path;

    /** MinIO 桶名称（采集方式为 MinIO 时使用） */
    private String bucket_name;

    /** 文件名规则 */
    private String filename_rule;

    /** 是否包含子目录 */
    private String is_contain_sub_directory;

    /** 子目录文件名规则 */
    private String sub_directory_filename_rule;

    /** 是否增量 */
    private String incremental;

    /** 文件更新时间 */
    private Date last_file_updated_date;

    /** 是否删除 */
    private String is_del;

    /** 是否分析 */
    private String is_analysis;

    private String storage_id;

    private String storage_name;

    private String storage_password;

    private String storage_server_ip;
    private String storage_server_port;
    private String storage_type;
    private String storage_username;
    private String storage_type_name;

    /* ================= getter / setter ================= */

    
    public String getStorage_id() {
        return storage_id;
    }

    public String getIn_file_config_id() {
		return in_file_config_id;
	}

	public void setIn_file_config_id(String in_file_config_id) {
		this.in_file_config_id = in_file_config_id;
	}

	public String getStorage_name() {
		return storage_name;
	}

	public void setStorage_name(String storage_name) {
		this.storage_name = storage_name;
	}

	public String getStorage_password() {
		return storage_password;
	}

	public void setStorage_password(String storage_password) {
		this.storage_password = storage_password;
	}

	public String getStorage_server_ip() {
		return storage_server_ip;
	}

	public void setStorage_server_ip(String storage_server_ip) {
		this.storage_server_ip = storage_server_ip;
	}

	public String getStorage_server_port() {
		return storage_server_port;
	}

	public void setStorage_server_port(String storage_server_port) {
		this.storage_server_port = storage_server_port;
	}

	public String getStorage_type() {
		return storage_type;
	}

	public void setStorage_type(String storage_type) {
		this.storage_type = storage_type;
	}

	public String getStorage_username() {
		return storage_username;
	}

	public void setStorage_username(String storage_username) {
		this.storage_username = storage_username;
	}

	public String getStorage_type_name() {
		return storage_type_name;
	}

	public void setStorage_type_name(String storage_type_name) {
		this.storage_type_name = storage_type_name;
	}

	public void setStorage_id(String storage_id) {
        this.storage_id = storage_id;
    }

    public String getRescatalog_id() {
        return rescatalog_id;
    }

    public void setRescatalog_id(String rescatalog_id) {
        this.rescatalog_id = rescatalog_id;
    }

    public String getIn_file_config_name() {
        return in_file_config_name;
    }

    public void setIn_file_config_name(String in_file_config_name) {
        this.in_file_config_name = in_file_config_name;
    }

    public String getInway() {
        return inway;
    }

    public void setInway(String inway) {
        this.inway = inway;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswd() {
        return passwd;
    }

    public void setPasswd(String passwd) {
        this.passwd = passwd;
    }

    public String getServer_ip() {
        return server_ip;
    }

    public void setServer_ip(String server_ip) {
        this.server_ip = server_ip;
    }

    public String getSource_file_path() {
        return source_file_path;
    }

    public void setSource_file_path(String source_file_path) {
        this.source_file_path = source_file_path;
    }

    public String getBucket_name() {
        return bucket_name;
    }

    public void setBucket_name(String bucket_name) {
        this.bucket_name = bucket_name;
    }

    public String getFilename_rule() {
        return filename_rule;
    }

    public void setFilename_rule(String filename_rule) {
        this.filename_rule = filename_rule;
    }

    public String getIs_contain_sub_directory() {
        return is_contain_sub_directory;
    }

    public void setIs_contain_sub_directory(String is_contain_sub_directory) {
        this.is_contain_sub_directory = is_contain_sub_directory;
    }

    public String getSub_directory_filename_rule() {
        return sub_directory_filename_rule;
    }

    public void setSub_directory_filename_rule(String sub_directory_filename_rule) {
        this.sub_directory_filename_rule = sub_directory_filename_rule;
    }

    public String getIncremental() {
        return incremental;
    }

    public void setIncremental(String incremental) {
        this.incremental = incremental;
    }

    public Date getLast_file_updated_date() {
        return last_file_updated_date;
    }

    public void setLast_file_updated_date(Date last_file_updated_date) {
        this.last_file_updated_date = last_file_updated_date;
    }

    public String getIs_del() {
        return is_del;
    }

    public void setIs_del(String is_del) {
        this.is_del = is_del;
    }

    public String getIs_analysis() {
        return is_analysis;
    }

    public void setIs_analysis(String is_analysis) {
        this.is_analysis = is_analysis;
    }
}