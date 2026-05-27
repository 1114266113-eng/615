package com.sunsheen.hkbp.dataaccess.db.bean;


import java.sql.SQLException;
import java.util.Iterator;
import java.util.Set;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.OneToMany;
import javax.persistence.OneToOne;
import javax.persistence.Table;
import javax.persistence.Transient;

import com.sunsheen.hkbp.dataaccess.common.bean.FieldMappingConfig;
import com.sunsheen.hkbp.dataaccess.common.bean.InDBConfigConnect;
import com.sunsheen.hkbp.dataaccess.common.bean.IncrementalRuleConfig;
import com.sunsheen.hkbp.dataaccess.common.bean.OutDBConfigConnect;
import com.sunsheen.hkbp.dataaccess.common.util.PublicVariables;

/**
 * 数据库接入配置实体类
 * 
 * @author wangbiao
 *
 */
@Entity(name = "DBConfig")
@Table(name = "in_db_config")
public class DBConfig {

	private String in_db_config_id;//配置id
	private String in_db_config_name;//数据库接入配置名称
//	private String db_config_id;//配置id
//	private String db_config_name;//配置中文名
//	private String task_id;//任务id
	private String target_connect_id;//目标数据库连接id
	private String target_table_name;//目标数据库表名
	private String dataclassid;//资料集id
	private String dataclassname;//资料集名称
	private String source_connect_id;//源数据库连接id
	private String source_table_name;//源数据库表名
	private String incremental;//增量方式
	private String incremental_type;//增量类型
	private String incremental_field;//增量字段
	//private String incremental_rule;//增量规则
	private String is_contain_file;//是否接入文件   Y/N
	private String file_fileds;//文件路径字段
	private String username;//用户名
	private String passwd;//密码
	private String repetition_strategy;//重复策略
	private InDBConfigConnect connect;//源数据库连接信息
	private OutDBConfigConnect tarConnect;//目标数据库连接信息
	private Set<IncrementalRuleConfig> ruleList;//增量规则信息List
	//private IncrementalRuleConfig incrementalRuleConfig;//增量规则信息
	private Set<FieldMappingConfig> fieldMapList;//字段映射信息List
	//private String sourceSql;//时间戳-sql语句
	//private String hdfsUrl;//文件存储到hdfs地址
	//private String batch;//批次
	//private Set<FieldMappingConfig> fieldMapListForTime;//时间戳-字段信息List
	//private Set<Map<String, Object>> allList;//全表对比-源表所有字段信息
	//private String sourceTableKey;全表对比-源表主键
	//private String targetTableKey;//全表对比-目标表主键
	//private String tempTableName;//全表对比-临时表名
	
	@Id
	@Column(name = "in_db_config_id")
	public String getIn_db_config_id() {
		return in_db_config_id;
	}
	public void setIn_db_config_id(String in_db_config_id) {
		this.in_db_config_id = in_db_config_id;
	}
	@Column(name = "in_db_config_name")
	public String getIn_db_config_name() {
		return in_db_config_name;
	}
	public void setIn_db_config_name(String in_db_config_name) {
		this.in_db_config_name = in_db_config_name;
	}
//	@Column(name = "task_id")
//	public String getTask_id() {
//		return task_id;
//	}
//	public void setTask_id(String task_id) {
//		this.task_id = task_id;
//	}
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
	@Column(name = "source_connect_id")
	public String getSource_connect_id() {
		return source_connect_id;
	}
	public void setSource_connect_id(String source_connect_id) {
		this.source_connect_id = source_connect_id;
	}
	@Column(name = "source_table_name")
	public String getSource_table_name() {
		return source_table_name;
	}
	public void setSource_table_name(String source_table_name) {
		this.source_table_name = source_table_name;
	}
	@Column(name = "incremental")
	public String getIncremental() {
		return incremental;
	}
	public void setIncremental(String incremental) {
		this.incremental = incremental;
	}
	@Column(name = "incremental_type")
	public String getIncremental_type() {
		return incremental_type;
	}
	public void setIncremental_type(String incremental_type) {
		this.incremental_type = incremental_type;
	}
	@Column(name = "incremental_field")
	public String getIncremental_field() {
		return incremental_field;
	}
	public void setIncremental_field(String incremental_field) {
		this.incremental_field = incremental_field;
	}
	@Column(name = "is_contain_file")
	public String getIs_contain_file() {
		return is_contain_file;
	}
	public void setIs_contain_file(String is_contain_file) {
		this.is_contain_file = is_contain_file;
	}
	@Column(name = "file_fileds")
	public String getFile_fileds() {
		return file_fileds;
	}
	public void setFile_fileds(String file_fileds) {
		this.file_fileds = file_fileds;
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
	
	@Column(name = "repetition_strategy")
	public String getRepetition_strategy(){
		return this.repetition_strategy;
	}
	public void setRepetition_strategy(String repetition_strategy){
		this.repetition_strategy = repetition_strategy;
	}
	@OneToOne
	@JoinColumn(name = "source_connect_id", insertable = false, updatable = false)
	public InDBConfigConnect getConnect() {
		return connect;
	}
	public void setConnect(InDBConfigConnect connect) {
		this.connect = connect;
	}
	@OneToOne
	@JoinColumn(name = "target_connect_id", insertable = false, updatable = false)
	public OutDBConfigConnect getTarConnect() {
		return tarConnect;
	}
	public void setTarConnect(OutDBConfigConnect tarConnect) {
		this.tarConnect = tarConnect;
	}
	@OneToMany(fetch = FetchType.EAGER, targetEntity = IncrementalRuleConfig.class)
	@JoinColumn(name = "in_db_config_id",insertable = false, updatable = false)
	public Set<IncrementalRuleConfig> getIncrementalRuleConfig() {
		return this.ruleList;
	}
	public void setIncrementalRuleConfig(Set<IncrementalRuleConfig> ruleList) {
		this.ruleList = ruleList;
	}
	@OneToMany(fetch = FetchType.EAGER, targetEntity = FieldMappingConfig.class)
	@JoinColumn(name = "in_db_config_id", referencedColumnName = "in_db_config_id")
	public Set<FieldMappingConfig> getFieldMapList() {
		return fieldMapList;
	}
	public void setFieldMapList(Set<FieldMappingConfig> fieldMapList) {
		this.fieldMapList = fieldMapList;
	}
//	@Transient
//	public String getSourceSql() {
//		return sourceSql;
//	}
//	public void setSourceSql(String sourceSql) {
//		this.sourceSql = sourceSql;
//	}
//	@Transient
//	public String getHdfsUrl() {
//		return hdfsUrl;
//	}
//	public void setHdfsUrl(String hdfsUrl) {
//		this.hdfsUrl = hdfsUrl;
//	}
//	@Transient
//	public String getBatch() {
//		return batch;
//	}
//	public void setBatch(String batch) {
//		this.batch = batch;
//	}
	
	
	//以上均为基础数据，以下为扩展数据
	//------------------------------初始化用方法
	public void initDBConfig() throws Exception{
		//初始化源表和目标表的主键
		String keyString = "";
		try{
			keyString = this.connect.getTablePrimary(this.source_table_name);
		}catch(SQLException e5){
			throw e5;
		}
		setSourceTablePrimaryKey(keyString);
		//setTargetTablePrimaryKey(this.tarConnect.getTablePrimary(this.target_table_name));
		//设置开始时间
		setStartTime(PublicVariables.getSystemTime("yyyy-MM-dd HH:mm:ss"));
		
		//若是增量接入，设置增量规则最大值
		
		if(PublicVariables.WHETHER_YES.equals(this.incremental)){
			//设置增量规则对象
			setIncrementalRuleObject();
			setSourceFieldMaxValue(this.getIncrementalRuleObject().getSource_field_maxvalue());
		}
	}
	
	private String batch;//批次
	@Transient
	public String getBatch() {
		return batch;
	}
	public void setBatch(String batch) {
		this.batch = batch;
	}
	private String hdfsDirPath;
	@Transient
	public String getHdfsDirPath(){
		return this.hdfsDirPath;
	}
	public void setHdfsDirPath(String hdfsDirPath){
		this.hdfsDirPath = hdfsDirPath;
	}
	
	/**
	 * 获取源表主键
	 * @return
	 */
	private String sourceTablePrimaryKey;//源表主键
	@Transient
	public String getSourceTablePrimaryKey() throws Exception {
		return this.sourceTablePrimaryKey;
	}
	public void setSourceTablePrimaryKey(String sourceTablePrimaryKey)throws Exception{
		this.sourceTablePrimaryKey = sourceTablePrimaryKey;
	}
	/**
	 * 获取目标表主键
	 */
	public String targetTablePrimaryKey;//目标表主键
	@Transient
	public String getTargetTablePrimaryKey() throws Exception {
		return this.targetTablePrimaryKey;
	}
	public void setTargetTablePrimaryKey(String targetTablePrimaryKey){
		this.targetTablePrimaryKey = targetTablePrimaryKey;
	}
	
	//--获取增量规则对象
	private IncrementalRuleConfig incrementalRuleConfig;
	@Transient
	public IncrementalRuleConfig getIncrementalRuleObject(){
		return this.incrementalRuleConfig;
	}
	public void setIncrementalRuleObject() throws Exception{
		//仅满足只有一个增量规则的情况
		for (Iterator<IncrementalRuleConfig> it = this.ruleList.iterator(); it
				.hasNext();) {
			this.incrementalRuleConfig = it.next();
		}
		try{
			this.incrementalRuleConfig.getIn_db_config_id();
		}catch(Exception e){
			throw new Exception("获取增量规则失败！");
		}
	}
	
	//-------------------DB_IN_MAIN模版中所需要
	/**
	 * 获取查询源表的sql语句   -DB_IN_ZLDATA.vm 中的SourceInput
	 * @return
	 */
	@Transient
	public String getSourceInputSql() throws Exception{
		IncrementalRuleConfig ruleMax = null;
		//--
		//String sql = "select  "+this.sourceTablePrimaryKey +" as K_SOURCE_ID,'"+this.in_db_config_id+"' as DB_CONFIG_ID,";
		//update 2019-01-03 修复字段类型bug
		String sql = "";
		if(this.connect.getDatabase_type().equals("ORACLE")){
			sql = "select  "+this.sourceTablePrimaryKey +"||'' as K_SOURCE_ID,'"+this.in_db_config_id+"' as DB_CONFIG_ID,";
		}else if(this.connect.getDatabase_type().equals("MYSQL")){
			sql = "select  concat("+this.sourceTablePrimaryKey +",'') as K_SOURCE_ID,'"+this.in_db_config_id+"' as DB_CONFIG_ID,";
		}else if(this.connect.getDatabase_type().equals("POSTGRESQL")){
			sql = "select  "+this.sourceTablePrimaryKey +"||'' as K_SOURCE_ID,'"+this.in_db_config_id+"' as DB_CONFIG_ID,";
		}else if(this.connect.getDatabase_type().equals("SQLSERVER")){
			sql = "select  *,convert(varchar(255),"+this.sourceTablePrimaryKey +") as K_SOURCE_ID from " + this.source_table_name;
		}
		for (Iterator<FieldMappingConfig> it = getFieldMapList().iterator(); it
				.hasNext();) {
			FieldMappingConfig fm = it.next();
			sql += fm.getSource_field() + ",";
		}
		//若需要接入文件
		if(PublicVariables.WHETHER_YES.equals(this.is_contain_file)){
			sql+= this.file_fileds +",";
		}//若是增量
		if(PublicVariables.WHETHER_YES.equals(this.incremental)){
			ruleMax = getIncrementalRuleObject();
			sql+=" '"+ruleMax.getSource_field()+"' as K_SOURCE_INCFIELD,"+ruleMax.getSource_field()+" as K_SOURCE_IF_VALUE,";
		}
		sql = sql.substring(0, sql.length() - 1);// 去掉最后一个逗号;
		sql += " from " + this.source_table_name;
		//若是增量
		if(PublicVariables.WHETHER_YES.equals(this.incremental)){
			sql+=" where "+ruleMax.toSqlCondition(this.connect.getDatabase_type());
		}
		System.out.println("getSourceInputSql="+sql);
		return sql;
	}
	
	/**
	 * 获取开始时间
	 * @return
	 */
	public String startTime;
	@Transient
	public String getStartTime(){
		return this.startTime;
	}
	public void setStartTime(String startTime){
		this.startTime = startTime;
	}
	
	/**
	 * 增量规则的最大值
	 */
	public String sourceFieldMaxValue;
	@Transient
	public String getSourceFieldMaxValue(){
		return this.sourceFieldMaxValue;
	}
	public void setSourceFieldMaxValue(String sourceFieldMaxValue){
		this.sourceFieldMaxValue = sourceFieldMaxValue;
	}
	
	//----------------------DB_IN_LAU遗漏与更新模版需要
	
	private String childTime;//子任务的查询时间
	@Transient
	public String getChildTime(){
		return this.childTime;
	}
	public void setChildTime(String childTime){
		this.childTime = childTime;
	}
	/**
	 * 
	 * @return
	 */
	@Transient
	public String getErrorBatchSql(){
		String sql = "SELECT idbe.* FROM in_db_batch_error idbe order by idbe.table_primary_value";
		
		return sql;
	}
	
	/**
	 * 
	 * @return
	 */
	@Transient
	public String getLauSourceInputSql() throws Exception{
		String sql = "select ";
		for (Iterator<FieldMappingConfig> it = getFieldMapList().iterator(); it
				.hasNext();) {
			FieldMappingConfig fm = it.next();
			sql += "voc."+fm.getSource_field() + ",";
		}
		sql+="voc."+getSourceTablePrimaryKey();
		//若需要接入文件
		if(PublicVariables.WHETHER_YES.equals(this.is_contain_file)){
			sql+=",voc."+this.file_fileds+" as K_FILE_FIELD";
		}
		sql+=" from "+this.source_table_name+" voc order by voc."+getSourceTablePrimaryKey();
		
		return sql;
	}
	
	/**
	 * 
	 * @return
	 * @throws Exception
	 */
	@Transient
	public String getTargetInputSql() throws Exception{
		String sql = "select * from "+this.target_table_name+" order by source_id";
		return sql;
	}
	
	//--------------DB_IN_ERROR需要的 
	@Transient
	public String getErSourceInputSql() throws Exception{
		String sql = "select ";
		for (Iterator<FieldMappingConfig> it = getFieldMapList().iterator(); it
				.hasNext();) {
			FieldMappingConfig fm = it.next();
			sql += "a."+fm.getSource_field() + ",";
		}
		//若需要接入文件
		if(PublicVariables.WHETHER_YES.equals(this.is_contain_file)){
			sql+=",a."+this.file_fileds+" as K_FILE_FIELD";
		}
		sql+="? as in_db_batch_error_id,? as K_SOURCE_ID from "+this.source_table_name+" a";
		sql+="where a."+getSourceTablePrimaryKey()+" = ?";
		return sql;
	}
	
	//---------------DB_IN_ALLDATA需要的
	@Transient
	public String getAllSql(){
		String sql = "select ";
		try{
//		String increvalue ="";
//		if(PublicVariables.WHETHER_YES.equals(this.incremental)){
//			increvalue = this.incremental_field+" as SYSSOURCEICVALUE,";
//		}
		for (FieldMappingConfig fm : getFieldMapList()) {
			sql +="a."+ fm.getSource_field() + ",";
		}
		//ORACLE
		if(this.connect.getDatabase_type().equals("ORACLE")){
			sql += this.sourceTablePrimaryKey+"||'' as K_SOURCE_ID,a.* from " + this.source_table_name +" a";
		}
		//else{
		//	sql = "select *,"+this.sourceTablePrimaryKey+" as K_SOURCE_ID from " + this.source_table_name;
		else if(this.connect.getDatabase_type().equals("MYSQL")){
			sql += "concat("+this.sourceTablePrimaryKey +",'') as K_SOURCE_ID from " + this.source_table_name + " a";
		}else if(this.connect.getDatabase_type().equals("POSTGRESQL")||this.connect.getDatabase_type().equals("KBDB")){
			sql += ""+this.sourceTablePrimaryKey +"||'' as K_SOURCE_ID from " + this.source_table_name + " a";
		}else if(this.connect.getDatabase_type().equals("SQLSERVER")){
			sql += "convert(varchar(255),"+this.sourceTablePrimaryKey +") as K_SOURCE_ID from " + this.source_table_name + " a";
		}
		//String sql = "select a."+this.sourceTablePrimaryKey+" as K_SOURCE_ID,"+increvalue+"a.* from " + this.source_table_name +" a";
		System.out.println("getAllSql="+sql);
		}catch(Exception e){
			e.printStackTrace();
		}
		return sql;
	}
	
	//-------------------19-05-17将全量采集按照字段映射来而非*
	
	//--------18-02-08 增加ZLDATA的sql语句
//	@Transient
//	public String getZlSql(){
//		String sql = "select a."+this.sourceTablePrimaryKey+" as K_SOURCE_ID,a.* from " + this.source_table_name +" a where "+getIncremental_field()+" ";
//		System.out.println("getAllSql="+sql);
//		return sql;
//	}
	
	//------------------sql查询语句采集
	
	private String sql_text;//查询语句
	@Column(name = "sql_text")
	public String getSql_text(){
		return this.sql_text;
	}
	public void setSql_text(String sql_text){
		this.sql_text = sql_text;
	}
	
	private String[] sourceSqlPrimaryKey;
	@Transient
	public String[] getSourceSqlPrimaryKey(){
		return this.sourceSqlPrimaryKey;
	}
	public void setSourceSqlPrimaryKey(String[] sourceSqlPrimaryKey){
		this.sourceSqlPrimaryKey = sourceSqlPrimaryKey;
	}
	public void initSqlTextDBConfig() throws Exception{
		//初始化源表和目标表的主键
		setSourceSqlPrimaryKey(getRepetition_strategy().toString().split(","));
		
		//设置开始时间
		setStartTime(PublicVariables.getSystemTime("yyyy-MM-dd HH:mm:ss"));
		
		//若是增量接入，设置增量规则最大值
		
		if(PublicVariables.WHETHER_YES.equals(this.incremental)){
			//设置增量规则对象
			setIncrementalRuleObject();
			setSourceFieldMaxValue(this.getIncrementalRuleObject().getSource_field_maxvalue());
		}
	}
	
	/**
	 * DB_IN_ALLSQLDATA.vm需要的
	 * @return
	 */
	@Transient
	public String getSourceInBySql(){
		String sourceSqlAboutId = "";
		/*
		for (int i = 0; i < sourceSqlPrimaryKey.length; i++) {
			sourceSqlAboutId += "hkdi."+sourceSqlPrimaryKey[i]+"||','||";
		}
		sourceSqlAboutId = sourceSqlAboutId.substring(0, sourceSqlAboutId.length()-7);
		*/
		
		if(sourceSqlPrimaryKey.length == 1){
			if(this.connect.getDatabase_type().equals("ORACLE")){
				sourceSqlAboutId += "hkdi."+sourceSqlPrimaryKey[0]+"||''";
			}else if(this.connect.getDatabase_type().equals("MYSQL")){
				sourceSqlAboutId += "concat(hkdi."+sourceSqlPrimaryKey[0]+",'')";
			}else if(this.connect.getDatabase_type().equals("POSTGRESQL")){
				sourceSqlAboutId += "hkdi."+sourceSqlPrimaryKey[0]+"||''";
			}else if(this.connect.getDatabase_type().equals("SQLSERVER")){
				sourceSqlAboutId += "convert(varchar(255),"+sourceSqlPrimaryKey[0]+")";
			}
		}else{
			for (int i = 0; i < sourceSqlPrimaryKey.length; i++) {
				//分情况
				if(this.connect.getDatabase_type().equals("ORACLE")){
					sourceSqlAboutId += "hkdi."+sourceSqlPrimaryKey[i]+"||','||";
				}else if(this.connect.getDatabase_type().equals("MYSQL")){
					sourceSqlAboutId += "hkdi."+sourceSqlPrimaryKey[i]+",',',";
				}else if(this.connect.getDatabase_type().equals("POSTGRESQL")){
					sourceSqlAboutId += "hkdi."+sourceSqlPrimaryKey[i]+"||','||";
				}else if(this.connect.getDatabase_type().equals("SQLSERVER")){
					sourceSqlAboutId += "convert(varchar(255),"+sourceSqlPrimaryKey[i]+")+','+";
				}
				//sourceViewAboutId += "hkdi."+sourceViewPrimaryKey[i]+"||','||";
			}
			//分情况
			if(this.connect.getDatabase_type().equals("ORACLE")){
				sourceSqlAboutId = sourceSqlAboutId.substring(0, sourceSqlAboutId.length()-7);
			}else if(this.connect.getDatabase_type().equals("MYSQL")){
				sourceSqlAboutId = "concat("+sourceSqlAboutId.substring(0, sourceSqlAboutId.length()-5)+")";
			}else if(this.connect.getDatabase_type().equals("POSTGRESQL")){
				sourceSqlAboutId = sourceSqlAboutId.substring(0, sourceSqlAboutId.length()-7);
			}else if(this.connect.getDatabase_type().equals("SQLSERVER")){
				sourceSqlAboutId = sourceSqlAboutId.substring(0, sourceSqlAboutId.length()-5);
			}
		}
		
		
		String sql = "select ("+sourceSqlAboutId+") as K_SOURCE_ID,hkdi.* from (" + this.sql_text +")hkdi";
		
		System.out.println("getAllSql="+sql);
		return sql;
	}
	
	@Transient
	public String getSourceInBySqlZL() throws Exception{
		IncrementalRuleConfig ruleMax = null;
		String sourceSqlAboutId = "";
		/*
		for (int i = 0; i < sourceSqlPrimaryKey.length; i++) {
			sourceSqlAboutId += "hkdi."+sourceSqlPrimaryKey[i]+"||','||";
		}
		sourceSqlAboutId = sourceSqlAboutId.substring(0, sourceSqlAboutId.length()-7);
		*/
		
		if(sourceSqlPrimaryKey.length == 1){
			if(this.connect.getDatabase_type().equals("ORACLE")){
				sourceSqlAboutId += "hkdi."+sourceSqlPrimaryKey[0]+"||''";
			}else if(this.connect.getDatabase_type().equals("MYSQL")){
				sourceSqlAboutId += "concat(hkdi."+sourceSqlPrimaryKey[0]+",'')";
			}else if(this.connect.getDatabase_type().equals("POSTGRESQL")){
				sourceSqlAboutId += "hkdi."+sourceSqlPrimaryKey[0]+"||''";
			}else if(this.connect.getDatabase_type().equals("SQLSERVER")){
				sourceSqlAboutId += "convert(varchar(255),"+sourceSqlPrimaryKey[0]+")";
			}
		}else{
			for (int i = 0; i < sourceSqlPrimaryKey.length; i++) {
				//分情况
				if(this.connect.getDatabase_type().equals("ORACLE")){
					sourceSqlAboutId += "hkdi."+sourceSqlPrimaryKey[i]+"||','||";
				}else if(this.connect.getDatabase_type().equals("MYSQL")){
					sourceSqlAboutId += "hkdi."+sourceSqlPrimaryKey[i]+",',',";
				}else if(this.connect.getDatabase_type().equals("POSTGRESQL")){
					sourceSqlAboutId += "hkdi."+sourceSqlPrimaryKey[i]+"||','||";
				}else if(this.connect.getDatabase_type().equals("SQLSERVER")){
					sourceSqlAboutId += "convert(varchar(255),"+sourceSqlPrimaryKey[i]+")+','+";
				}
				//sourceViewAboutId += "hkdi."+sourceViewPrimaryKey[i]+"||','||";
			}
			//分情况
			if(this.connect.getDatabase_type().equals("ORACLE")){
				sourceSqlAboutId = sourceSqlAboutId.substring(0, sourceSqlAboutId.length()-7);
			}else if(this.connect.getDatabase_type().equals("MYSQL")){
				sourceSqlAboutId = "concat("+sourceSqlAboutId.substring(0, sourceSqlAboutId.length()-5)+")";
			}else if(this.connect.getDatabase_type().equals("POSTGRESQL")){
				sourceSqlAboutId = sourceSqlAboutId.substring(0, sourceSqlAboutId.length()-7);
			}else if(this.connect.getDatabase_type().equals("SQLSERVER")){
				sourceSqlAboutId = sourceSqlAboutId.substring(0, sourceSqlAboutId.length()-5);
			}
		}
		
		
		String sql = "select  ("+sourceSqlAboutId+") as K_SOURCE_ID,'"+this.in_db_config_id+"' as DB_CONFIG_ID,";
		
		for (Iterator<FieldMappingConfig> it = getFieldMapList().iterator(); it
				.hasNext();) {
			FieldMappingConfig fm = it.next();
			sql += "hkdi."+fm.getSource_field() + ",";
		}
		//若是增量
		if(PublicVariables.WHETHER_YES.equals(this.incremental)){
			ruleMax = getIncrementalRuleObject();
			sql+=" '"+ruleMax.getSource_field()+"' as K_SOURCE_INCFIELD,hkdi."+ruleMax.getSource_field()+" as K_SOURCE_IF_VALUE,";
		}
		sql = sql.substring(0, sql.length() - 1);// 去掉最后一个逗号;
		sql += " from (" + this.sql_text +")hkdi";
		//若是增量
		if(PublicVariables.WHETHER_YES.equals(this.incremental)){
			sql+=" where hkdi."+ruleMax.toSqlCondition(this.connect.getDatabase_type());
		}
		System.out.println("getSourceInputSql="+sql);
		return sql;
	}
	
	//------------------------VIEW视图采集
	/**
	 * 配置的id标识字段
	 */
	private String[] sourceViewPrimaryKey;
	@Transient
	public String[] getSourceViewPrimaryKey(){
		return this.sourceViewPrimaryKey;
	}
	public void setSourceViewPrimaryKey(String[] sourceViewPrimaryKey){
		this.sourceViewPrimaryKey = sourceViewPrimaryKey;
	}
	public void initViewDBConfig() throws Exception{
		//初始化源表和目标表的主键
		setSourceViewPrimaryKey(getRepetition_strategy().toString().split(","));
		
		//设置开始时间
		setStartTime(PublicVariables.getSystemTime("yyyy-MM-dd HH:mm:ss"));
		
		//若是增量接入，设置增量规则最大值
		
		if(PublicVariables.WHETHER_YES.equals(this.incremental)){
			//设置增量规则对象
			setIncrementalRuleObject();
			setSourceFieldMaxValue(this.getIncrementalRuleObject().getSource_field_maxvalue());
		}
	}
	
	/**
	 * DB_IN_ALLVIEWDATA.vm
	 * @return
	 */
	@Transient
	public String getSourceInByView(){
		String sourceViewAboutId = "";
		if(sourceViewPrimaryKey.length == 1){
			if(this.connect.getDatabase_type().equals("ORACLE")){
				sourceViewAboutId += "hkdi."+sourceViewPrimaryKey[0]+"||''";
			}else if(this.connect.getDatabase_type().equals("MYSQL")){
				sourceViewAboutId += "concat(hkdi."+sourceViewPrimaryKey[0]+",'')";
			}else if(this.connect.getDatabase_type().equals("POSTGRESQL")){
				sourceViewAboutId += "hkdi."+sourceViewPrimaryKey[0]+"||''";
			}else if(this.connect.getDatabase_type().equals("SQLSERVER")){
				sourceViewAboutId += "convert(varchar(255),"+sourceViewPrimaryKey[0]+")";
			}
		}else{
			for (int i = 0; i < sourceViewPrimaryKey.length; i++) {
				//分情况
				if(this.connect.getDatabase_type().equals("ORACLE")){
					sourceViewAboutId += "hkdi."+sourceViewPrimaryKey[i]+"||','||";
				}else if(this.connect.getDatabase_type().equals("MYSQL")){
					sourceViewAboutId += "hkdi."+sourceViewPrimaryKey[i]+",',',";
				}else if(this.connect.getDatabase_type().equals("POSTGRESQL")){
					sourceViewAboutId += "hkdi."+sourceViewPrimaryKey[i]+"||','||";
				}else if(this.connect.getDatabase_type().equals("SQLSERVER")){
					sourceViewAboutId += "convert(varchar(255),"+sourceViewPrimaryKey[i]+")+','+";
				}
				//sourceViewAboutId += "hkdi."+sourceViewPrimaryKey[i]+"||','||";
			}
			//分情况
			if(this.connect.getDatabase_type().equals("ORACLE")){
				sourceViewAboutId = sourceViewAboutId.substring(0, sourceViewAboutId.length()-7);
			}else if(this.connect.getDatabase_type().equals("MYSQL")){
				sourceViewAboutId = "concat("+sourceViewAboutId.substring(0, sourceViewAboutId.length()-5)+")";
			}else if(this.connect.getDatabase_type().equals("POSTGRESQL")){
				sourceViewAboutId = sourceViewAboutId.substring(0, sourceViewAboutId.length()-7);
			}else if(this.connect.getDatabase_type().equals("SQLSERVER")){
				sourceViewAboutId = sourceViewAboutId.substring(0, sourceViewAboutId.length()-5);
			}
		}
		
		//sourceViewAboutId = sourceViewAboutId.substring(0, sourceViewAboutId.length()-7);
		String sql = "select ("+sourceViewAboutId+") as K_SOURCE_ID,hkdi.* from " + this.source_table_name +" hkdi";
		System.out.println("getSourceInByView="+sql);
		return sql;
	}
	
	/**
	 * DB_IN_ZLVIEWDATA.vm
	 * @return
	 * @throws Exception
	 */
	@Transient
	public String getSourceInByViewZL() throws Exception{
		IncrementalRuleConfig ruleMax = null;
		String sourceViewAboutId = "";
		/*
		for (int i = 0; i < sourceViewPrimaryKey.length; i++) {
			sourceViewAboutId += "hkdi."+sourceViewPrimaryKey[i]+"||','||";
		}
		sourceViewAboutId = sourceViewAboutId.substring(0, sourceViewAboutId.length()-7);
		*/
		if(sourceViewPrimaryKey.length == 1){
			if(this.connect.getDatabase_type().equals("ORACLE")){
				sourceViewAboutId += "hkdi."+sourceViewPrimaryKey[0]+"||''";
			}else if(this.connect.getDatabase_type().equals("MYSQL")){
				sourceViewAboutId += "concat(hkdi."+sourceViewPrimaryKey[0]+",'')";
			}else if(this.connect.getDatabase_type().equals("POSTGRESQL")){
				sourceViewAboutId += "hkdi."+sourceViewPrimaryKey[0]+"||''";
			}else if(this.connect.getDatabase_type().equals("SQLSERVER")){
				sourceViewAboutId += "convert(varchar(255),"+sourceViewPrimaryKey[0]+")";
			}
		}else{
			for (int i = 0; i < sourceViewPrimaryKey.length; i++) {
				//分情况
				if(this.connect.getDatabase_type().equals("ORACLE")){
					sourceViewAboutId += "hkdi."+sourceViewPrimaryKey[i]+"||','||";
				}else if(this.connect.getDatabase_type().equals("MYSQL")){
					sourceViewAboutId += "hkdi."+sourceViewPrimaryKey[i]+",',',";
				}else if(this.connect.getDatabase_type().equals("POSTGRESQL")){
					sourceViewAboutId += "hkdi."+sourceViewPrimaryKey[i]+"||','||";
				}else if(this.connect.getDatabase_type().equals("SQLSERVER")){
					sourceViewAboutId += "convert(varchar(255),"+sourceViewPrimaryKey[i]+")+','+";
				}
				//sourceViewAboutId += "hkdi."+sourceViewPrimaryKey[i]+"||','||";
			}
			//分情况
			if(this.connect.getDatabase_type().equals("ORACLE")){
				sourceViewAboutId = sourceViewAboutId.substring(0, sourceViewAboutId.length()-7);
			}else if(this.connect.getDatabase_type().equals("MYSQL")){
				sourceViewAboutId = "concat("+sourceViewAboutId.substring(0, sourceViewAboutId.length()-5)+")";
			}else if(this.connect.getDatabase_type().equals("POSTGRESQL")){
				sourceViewAboutId = sourceViewAboutId.substring(0, sourceViewAboutId.length()-7);
			}else if(this.connect.getDatabase_type().equals("SQLSERVER")){
				sourceViewAboutId = sourceViewAboutId.substring(0, sourceViewAboutId.length()-5);
			}
		}
		String sql = "select  ("+sourceViewAboutId+") as K_SOURCE_ID,'"+this.in_db_config_id+"' as DB_CONFIG_ID,";
		
		for (Iterator<FieldMappingConfig> it = getFieldMapList().iterator(); it
				.hasNext();) {
			FieldMappingConfig fm = it.next();
			sql += "hkdi."+fm.getSource_field() + ",";
		}
		//若是增量
		if(PublicVariables.WHETHER_YES.equals(this.incremental)){
			ruleMax = getIncrementalRuleObject();
			sql+=" '"+ruleMax.getSource_field()+"' as K_SOURCE_INCFIELD,hkdi."+ruleMax.getSource_field()+" as K_SOURCE_IF_VALUE,";
		}
		sql = sql.substring(0, sql.length() - 1);// 去掉最后一个逗号;
		sql += " from "+this.source_table_name +" hkdi ";
		//若是增量
		if(PublicVariables.WHETHER_YES.equals(this.incremental)){
			sql+=" where hkdi."+ruleMax.toSqlCondition(this.connect.getDatabase_type());
		}
		System.out.println("getSourceInByViewZL="+sql);
		return sql;
	}
	
	
}