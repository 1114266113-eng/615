package com.sunsheen.gbd.excelimport.configuration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Sheet;
import org.dom4j.Document;
import org.dom4j.Element;

import com.sunsheen.gbd.common.resource.ResourceReader;
import com.sunsheen.gbd.excelimport.strategy.PagedExcelResultCollector;
import com.sunsheen.jfids.system.config.Configs;

/**
 * 导入配置
 * @filename:
 * @filedescription:
 * @copyright:版权所有(C)2009-2050
 * @company:成都淞幸科技有限责任公司
 * @summary:
 * @othersummary:
 * @finisheddate:
 * @modifyrecords:
 * @version:1.0.0
 * @date:wugz/2015-2-21
 */
public final class ExcelConfiguration implements Configuration {
	// 配置
	private static Database database=null;
	private static ExcelConfiguration configuration=null;
	private static Map<String,ExcelConfiguration> configurationMapping=null;
	private Context context=null;
	private FormulaEvaluator formulaEvaluator=null;
	// 属性
	private String id=null;
	private String table=null;
	private String pkey=null;
	private String ptable=null;
	private String primaryKey=null;
	private Datasource datasource=null;
	private List<Field> fields=null;
	private Strategy strategy=null;

	/**
	 * 构造函数
	 */
	private ExcelConfiguration(){
	}

	/**
	 * 构造函数
	 * @param configurationElm
	 */
	public ExcelConfiguration(Element configurationElm){
		Element datasource=configurationElm.element("datasource");
		Element insert=configurationElm.element("insert");
		// 配置Id、导入表、主键
		this.id=configurationElm.attributeValue("id");
		this.table=insert.attributeValue("table");
		this.primaryKey=insert.attributeValue("primaryKey");
		this.pkey=insert.attributeValue("pkey");
		this.ptable=insert.attributeValue("ptable");
		// 导入数据源
		this.datasource=configuration.new Datasource();
		String sheet=datasource.attributeValue("sheet");
		String startRow=datasource.attributeValue("startRow");
		String endRow=datasource.attributeValue("endRow");
		String pageSize=datasource.attributeValue("pageSize");
		this.datasource.setSheet((null!=sheet&&!"".equals(sheet)) ? Integer.parseInt(sheet) : -1);
		this.datasource.setStartRow((null!=startRow&&!"".equals(startRow)) ? Integer.parseInt(startRow) : -1);
		this.datasource.setEndRow((null!=endRow&&!"".equals(endRow)&&!Configuration.system.SYS_END.equals(endRow)) ? Integer.parseInt(endRow) : -1);
		this.datasource.setPageSize((null!=pageSize&&!"".equals(pageSize)&&!Configuration.system.SYS_DEFAULT.equals(pageSize)) ? Integer.parseInt(pageSize) : -1);
		// 导入字段
		this.fields=new ArrayList<Field>();
		List<Element> impFields=insert.elements("field");
		for(Element field:impFields){
			// 普通字段
			Field fd=configuration.new Field();
			fd.setName(field.attributeValue("name"));
			fd.setValue(field.attributeValue("value"));
			fd.setVtype(field.attributeValue("type"));
			fd.setMsg(field.attributeValue("msg"));
			fd.setIsnull(Boolean.parseBoolean(null!=field.attributeValue("isnull")&&!"".equals(field.attributeValue("isnull")) ? field.attributeValue("isnull") : "false"));
			fd.setIgnored(Boolean.parseBoolean(null!=field.attributeValue("ignored")&&!"".equals(field.attributeValue("ignored")) ? field.attributeValue("ignored") : "false"));
			fd.setFormat(null!=field.attributeValue("format")&&!"".equals(field.attributeValue("format")) ? field.attributeValue("format") : "");
			fields.add(fd);
		}
		// 导入策略
		// 校验
		this.strategy=configuration.new Strategy();
		Element strategy=configurationElm.element("strategy");
		Element validate=strategy.element("validate");
		this.strategy.setValidate(null!=validate.attributeValue("mode")&&!"".equals(validate.attributeValue("mode")) ? validate.attributeValue("mode") : Configuration.system.SYS_AFTER);
		this.strategy.setValidateClass(null!=validate.attributeValue("class")&&!"".equals(validate.attributeValue("class")) ? validate.attributeValue("class") : null);
		// 异常
		Element exception=strategy.element("exception");
		this.strategy.setResultCollector(new PagedExcelResultCollector(this.id));
		this.strategy.getResultCollector().setCollect(null!=exception.attributeValue("collect")&&!"".equals(exception.attributeValue("collect")) ? exception.attributeValue("collect") : Configuration.system.SYS_LOG);
		String dir = Configs.get("StromsAndFloodsConfigs.import_log");
	    this.strategy.getResultCollector().setDirectory((dir != null) && (!"".equals(dir)) ? dir : null);
		//this.strategy.getResultCollector().setDirectory(null!=exception.attributeValue("directory")&&!"".equals(exception.attributeValue("directory")) ? exception.attributeValue("directory") : null);
	}

	/**
	 * 返回上下文
	 * @return
	 */
	public Context getContext(){
		return context;
	}

	/**
	 * 设置上下文
	 * @param context
	 */
	public void setContext(Context context){
		this.context=context;
	}

	public FormulaEvaluator getFormulaEvaluator(){
		return formulaEvaluator;
	}

	public void setFormulaEvaluator(FormulaEvaluator formulaEvaluator){
		this.formulaEvaluator=formulaEvaluator;
	}

	/**
	 * 加载导入配置
	 * @param mainConfigurationXml 导入配置文件path
	 */
	public static void loadConfiguration(String mainConfigurationXml){
		if(null!=mainConfigurationXml&&!"".equals(mainConfigurationXml)){
			Document doc=ResourceReader.readXml(mainConfigurationXml);
			if(null!=doc){
				// 获取数据库连接资源
				configuration=new ExcelConfiguration();
				Element db=doc.getRootElement().element("database");
				List<Element> attributes=db.elements();
				Map<String,String> map=new HashMap<String,String>();
				map.put("type",(null!=db.attributeValue("type")&&!"".equals(db.attributeValue("type"))) ? db.attributeValue("type") : "oracle");
				for(Element attribute:attributes){
					map.put(attribute.getName(),attribute.getTextTrim());
				}
				database=configuration.new Database(map.get("type"),map.get("driver"),map.get("url"),map.get("user"),map.get("password"));
				// 获取导入配置
				configurationMapping=new HashMap<String,ExcelConfiguration>();
				List<Element> configs=doc.getRootElement().elements("config");
				System.out.println("配置大小"+configs.size());
				for(Element config:configs){
					System.out.println("配置的地址："+config.attributeValue("resource"));
					Document configDoc=ResourceReader.readXml(config.attributeValue("resource"));
					getConfiguration(configDoc);
				}
			}
		}
	}

	/**
	 * 获得配置
	 * @param configDoc
	 */
	public static void getConfiguration(Document configDoc){
		if(null!=configDoc){
			List<Element> imports=configDoc.getRootElement().elements("import");
			for(Element imp:imports){
				configurationMapping.put(imp.attributeValue("id"),new ExcelConfiguration(imp));
			}
		}
	}

	public static Map<String, ExcelConfiguration> getConfigurationMapping() {
		return configurationMapping;
	}

	public static void setConfigurationMapping(
			Map<String, ExcelConfiguration> configurationMapping) {
		ExcelConfiguration.configurationMapping = configurationMapping;
	}

	/**
	 * 获得数据库配置
	 * @return
	 */
	public static Database getDatabase(){
		if(null!=database){
			return database;
		}
		return null;
	}

	/**
	 * 通过配置Id获得导入配置信息
	 * @param id
	 * @return
	 */
	public static ExcelConfiguration getConfiguration(String id){
		if(configurationMapping.size()>0&&configurationMapping.containsKey(id)){
			return configurationMapping.get(id);
		}
		return null;
	}

	/**
	 * 返回配置Id
	 * @return
	 */
	public String getId(){
		return this.id;
	}

	/**
	 * 返回导入表
	 * @return
	 */
	public String getTable(){
		return this.table;
	}

	/**
	 * 返回主键
	 * @return
	 */
	public String getPrimaryKey(){
		return primaryKey;
	}
	/**
	 * 返回联合主键
	 * @return
	 */
	public String getPkey() {
		return pkey;
	}
	/**
	 * 返回父表
	 * @return
	 */
	public String getPtable() {
		return ptable;
	}


	/**
	 * 获得数据源
	 * @return
	 */
	public Datasource getDatasource(){
		if(null!=datasource){
			return datasource;
		}
		return null;
	}

	/**
	 * 返回导入字段集
	 * @return
	 */
	public List<Field> getFields(){
		return this.fields;
	}

	/**
	 * 返回导入策略
	 * @return
	 */
	public Strategy getStrategy(){
		return this.strategy;
	}

	/**
	 * 数据库配置
	 * @filename:
	 * @filedescription:
	 * @copyright:版权所有(C)2009-2050
	 * @company:成都淞幸科技有限责任公司
	 * @summary:
	 * @othersummary:
	 * @finisheddate:
	 * @modifyrecords:
	 * @version:1.0.0
	 * @date:wugz/2015-2-21
	 */
	public class Database {
		/**
		 * 构造函数
		 * @param type
		 * @param driver
		 * @param url
		 * @param user
		 * @param password
		 */
		public Database(String type,String driver,String url,String user,String password){
			this.type=type;
			this.driver=driver;
			this.url=url;
			this.user=user;
			this.password=password;
		}

		public String getType(){
			return type;
		}

		public String getDriver(){
			return driver;
		}

		protected void setType(String type){
			this.type=type;
		}

		protected void setDriver(String driver){
			this.driver=driver;
		}

		public String getUrl(){
			return url;
		}

		protected void setUrl(String url){
			this.url=url;
		}

		public String getUser(){
			return user;
		}

		protected void setUser(String user){
			this.user=user;
		}

		public String getPassword(){
			return password;
		}

		protected void setPassword(String password){
			this.password=password;
		}

		public String toString(){
			return "{type:"+this.type+", driver:"+this.driver+", url:"+this.url+", user:"+this.user+", password:"+this.password+"}";
		}

		private String type=null;
		private String driver=null;
		private String url=null;
		private String user=null;
		private String password=null;
	}
	/**
	 * 导入数据源
	 * @filename:
	 * @filedescription:
	 * @copyright:版权所有(C)2009-2050
	 * @company:成都淞幸科技有限责任公司
	 * @summary:
	 * @othersummary:
	 * @finisheddate:
	 * @modifyrecords:
	 * @version:1.0.0
	 * @date:wugz/2015-2-21
	 */
	public class Datasource {
		public Sheet getExcelSheet(){
			return excelSheet;
		}

		public void setExcelSheet(Sheet excelSheet){
			this.excelSheet=excelSheet;
		}

		public String getExcelFile(){
			return excelFile;
		}

		public void setExcelFile(String excelFile){
			this.excelFile=excelFile;
		}

		public Datasource(){
		}

		public int getSheet(){
			return sheet;
		}

		public int getStartRow(){
			return startRow;
		}

		public int getEndRow(){
			return endRow;
		}

		public int getPageSize(){
			return pageSize;
		}

		protected void setSheet(int sheet){
			this.sheet=sheet;
		}

		protected void setStartRow(int startRow){
			this.startRow=startRow;
		}

		protected void setEndRow(int endRow){
			this.endRow=endRow;
		}

		protected void setPageSize(int pageSize){
			this.pageSize=pageSize;
		}

		private String excelFile=null;
		private Sheet excelSheet=null;
		private int sheet=-1;
		private int startRow=-1;
		private int endRow=-1;
		private int pageSize=-1;
	}
	/**
	 * 导入字段
	 * @filename:
	 * @filedescription:
	 * @copyright:版权所有(C)2009-2050
	 * @company:成都淞幸科技有限责任公司
	 * @summary:
	 * @othersummary:
	 * @finisheddate:
	 * @modifyrecords:
	 * @version:1.0.0
	 * @date:wugz/2015-2-21
	 */
	public class Field {
		public Field(){
		}

		public String getName(){
			return name;
		}

		public String getValue(){
			return value;
		}

		public String getFormat(){
			return format;
		}

		public String getVtype(){
			return vtype;
		}

		public boolean isIgnored(){
			return ignored;
		}
		
		public boolean getIsnull(){
			return isnull;
		}
		
		public String getMsg(){
			return msg;
		}
		
		protected void setName(String name){
			this.name=name;
		}

		protected void setValue(String value){
			this.value=value;
		}

		protected void setFormat(String format){
			this.format=format;
		}

		protected void setVtype(String vtype){
			this.vtype=vtype;
		}

		protected void setIgnored(boolean ignored){
			this.ignored=ignored;
		}
		
	
		protected void setIsnull(boolean isnull){
			this.isnull=isnull;
		}
		
		protected void setMsg(String msg){
			this.msg=msg;
		}
		
		public String toString(){
			StringBuffer buffer=new StringBuffer();
			buffer.append("{name:").append(name).append(", ");
			buffer.append("value:").append(value).append(", ");
			buffer.append("format:").append(format).append(", ");
			buffer.append("vtype:").append(vtype).append(", ");
			buffer.append("ignored:").append(ignored).append("}");
			return buffer.toString();
		}

		private String name=null;
		private String value=null;
		// 指定数字和日期类型的格式
		private String format=null;
		// 值类型:string,number,date
		private String vtype=null;
		private boolean ignored=false;
		private boolean isnull=false;
		private String msg=null;
	}
	/**
	 * 导入策略
	 * @filename:
	 * @filedescription:
	 * @copyright:版权所有(C)2009-2050
	 * @company:成都淞幸科技有限责任公司
	 * @summary:
	 * @othersummary:
	 * @finisheddate:
	 * @modifyrecords:
	 * @version:1.0.0
	 * @date:wugz/2015-2-21
	 */
	public class Strategy {
		public String getSerialID(){
			return serialID;
		}

		public String getValidate(){
			return validate;
		}

		public String getValidateClass(){
			return validateClass;
		}

		public PagedExcelResultCollector getResultCollector(){
			return resultCollector;
		}

		public void setSerialID(String serialID){
			this.serialID=serialID;
		}

		public void setValidate(String validate){
			this.validate=validate;
		}

		public void setValidateClass(String validateClass){
			this.validateClass=validateClass;
		}

		public void setResultCollector(PagedExcelResultCollector resultCollector){
			this.resultCollector=resultCollector;
		}

		// 导入序列唯一号(用于数据验证)
		private String serialID=null;
		private String validate=null;
		private String validateClass=null;
		// 异常策略
		private PagedExcelResultCollector resultCollector=null;
	}
}
