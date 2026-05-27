package com.sunsheen.gbd.excelimport.handler;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.sunsheen.gbd.excelimport.configuration.Configuration;
import com.sunsheen.gbd.excelimport.configuration.ExcelConfiguration;
import com.sunsheen.gbd.excelimport.configuration.ExcelConfiguration.Field;



/**
 * PagedStatement语句资源
 * @filename:
 * @filedescription:
 * @copyright:版权所有(C)2009-2050
 * @company:成都淞幸科技有限责任公司
 * @summary:
 * @othersummary:
 * @finisheddate:
 * @modifyrecords:
 * @version:1.0.0
 * @date:wugz/2015-2-27
 */
public final class PagedStatementResource {
	private PagedStatementResource(){
	}

	private String insertSql=null;
	private List<PagedStatementParameter> paramList=new ArrayList<PagedStatementParameter>();

	protected void setInsertSql(String insertSql){
		this.insertSql=insertSql;
	}

	/**
	 * 返回insert语句
	 * @return
	 */
	public String getInsertSql(){
		return insertSql;
	}

	/**
	 * 返回PreparedStatement参数列表
	 * @return
	 */
	public List<PagedStatementParameter> getParamList(){
		return paramList;
	}

	/**
	 * 返回查询某字段最大值的下一个值的sql
	 * @param table
	 * @param name
	 * @return
	 */
	private static String getQueryNextSql(String table,String name){
		String type=ExcelConfiguration.getDatabase().getType();
		if("oracle".equals(type)){
			return "select nvl(max("+name+"),0)+1 as next_"+name+" from "+table+"";
		}
		return null;
	}

	/**
	 * 获得Resource
	 * @param ec
	 * @return
	 */
	public static PagedStatementResource getResource(ExcelConfiguration ec){
		List<Field> fields=ec.getFields();
		StringBuffer insert0=new StringBuffer();
		StringBuffer values0=new StringBuffer();
		for(Field field:fields){
			insert0.append(field.getName()).append(", ");
			if(null!=field.getValue()&&Configuration.system.isSQLVar(field.getValue())){
				String query=field.getValue();
				query=query.substring(query.indexOf(Configuration.system.SYS_SQL+"{")+5,query.lastIndexOf("}")).trim();
				values0.append("("+query+"); ");
			}else if(null!=field.getValue()&&Configuration.system.isSQLString(field.getValue())&&!field.getValue().contains("MAX")){
				String query=field.getValue();
				query=query.substring(query.indexOf(Configuration.system.SYS_SQL+"{")+5,query.lastIndexOf("}")).trim();
				values0.append("("+query+"); ");
			}else if(null!=field.getValue()&&Configuration.system.isSQLString(field.getValue())&&field.getValue().contains("MAX")){
				values0.append("("+getQueryNextSql(ec.getTable(),field.getName())+"); ");
			}else{
				values0.append(""+field.getValue()+"; ");
			}
		}
		// 组装成普通sql语句
		String insert=insert0.toString();
		insert=insert.substring(0,insert.lastIndexOf(","));
		String values1=values0.toString();
		values1=values1.substring(0,values1.lastIndexOf(";"));
		// 组装成PreparedStatement语句
		PagedStatementResource resource=new PagedStatementResource();
		StringBuffer values2=new StringBuffer();
		String[] vals=values1.split(";");
		int indexed=1;
		Pattern pat=Pattern.compile("\\$C\\{[0-9]+\\}");
		for(int e=0;e<vals.length;e++){
			String val=vals[e].trim();
			if(Configuration.system.isExpression(val)){
				// 系统变量
				resource.getParamList().add(resource.new PagedStatementParameter("system",indexed++,-1,val,fields.get(e)));
				values2.append("?, ");
			}else if(val.indexOf("$C")!=-1){
				// 普通变量或表达式
				Matcher match=pat.matcher(val);
				while(match.find()){
					String tmp=match.group();
					val=val.replace(tmp,"?");
					int cellIndexed=Integer.parseInt(tmp.substring(tmp.indexOf("{")+1,tmp.indexOf("}")).trim());
					resource.getParamList().add(resource.new PagedStatementParameter("var",indexed++,cellIndexed,tmp,fields.get(e)));
				}
				values2.append(""+val+", ");
			}else if(Configuration.system.isSQLString(fields.get(e).getValue())){
				// 常量SQL语句,无须传参
				// resource.getParamList().add(resource.new PagedStatementParameter("const",-1,-1,val,fields.get(e)));
				values2.append(""+val+", ");
			}else{
				// 常量
				resource.getParamList().add(resource.new PagedStatementParameter("const",indexed++,-1,val,fields.get(e)));
				values2.append("?, ");
			}
		}
		String values=values2.toString();
		values=values.substring(0,values.lastIndexOf(","));
		resource.setInsertSql("insert into "+ec.getTable()+"("+insert+")values("+values+")");
		return resource;
	}

	/**
	 * 参数
	 * @filename:
	 * @filedescription:
	 * @copyright:版权所有(C)2009-2050
	 * @company:成都淞幸科技有限责任公司
	 * @summary:
	 * @othersummary:
	 * @finisheddate:
	 * @modifyrecords:
	 * @version:1.0.0
	 * @date:wugz/2015-2-27
	 */
	public class PagedStatementParameter {
		/*
		 * 构造函数
		 */
		public PagedStatementParameter(String xtype,int indexed,int cellIndexed,Object value,Field field){
			this.xtype=xtype;
			this.indexed=indexed;
			this.cellIndexed=cellIndexed;
			this.value=value;
			this.field=field;
		}

		public String getXtype(){
			return xtype;
		}

		public int getIndexed(){
			return indexed;
		}

		public int getCellIndexed(){
			return cellIndexed;
		}

		public Object getValue(){
			return value;
		}

		public Field getField(){
			return field;
		}

		public void setXtype(String xtype){
			this.xtype=xtype;
		}

		public void setIndexed(int indexed){
			this.indexed=indexed;
		}

		public void setCellIndexed(int cellIndexed){
			this.cellIndexed=cellIndexed;
		}

		public void setValue(Object value){
			this.value=value;
		}

		public void setField(Field field){
			this.field=field;
		}

		/**
		 * 参数类型(常量,变量)
		 */
		private String xtype=null;
		/**
		 * 参数索引值
		 */
		private int indexed=-1;
		/**
		 * 对应的单元格索引
		 */
		private int cellIndexed=-1;
		/**
		 * 参数值
		 */
		private Object value=null;
		/**
		 * 所属field
		 */
		private Field field=null;
	}
}
