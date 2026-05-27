package com.sunsheen.gbd.excelimport.configuration;

/**
 * 配置接口
 * @filename:
 * @filedescription:
 * @copyright:版权所有(C)2009-2050
 * @company:成都淞幸科技有限责任公司
 * @summary:
 * @othersummary:
 * @finisheddate:
 * @modifyrecords:
 * @version:1.0.0
 * @date:wugz/2015-2-25
 */
public interface Configuration {
	public class system {
		// attribute value
		public final static String SYS_DEFAULT="DEFAULT";
		public final static String SYS_START="START";
		public final static String SYS_END="END";
		// expression
		public final static String SYS_SID="$SYS{SID}";
		public final static String SYS_UUID="$SYS{UUID}";
		public final static String SYS_DATE="$SYS{DATE}";
		public final static String SYS_STARTROW="$SYS{STARTROW}";
		public final static String SYS_ENDROW="$SYS{ENDROW}";
		// session
		public final static String SYS_USERID="$SYS{USERID}";
		public final static String SYS_USERNAME="$SYS{USERNAME}";
		public final static String SYS_ORGID="$SYS{ORGID}";
		public final static String SYS_ORGNAME="$SYS{ORGNAME}";
		public final static String SYS_ROLEID="$SYS{ROLEID}";
		public final static String SYS_ROLENAME="$SYS{ROLENAME}";
		// sql
		public final static String SYS_SQL="$SQL";
		public final static String SYS_SQL_MAX="$SQL{MAX}";
		// strategy
		public final static String SYS_IMMEDIATE="IMMEDIATE";
		public final static String SYS_AFTER="AFTER";
		public final static String SYS_LIST="LIST";
		public final static String SYS_LOG="LOG";

		/**
		 * 是否系统表达式
		 * @return
		 */
		public static boolean isExpression(String expr){
			if(SYS_SID.equals(expr)){
				return true;
			}else if(SYS_UUID.equals(expr)){
				return true;
			}else if(SYS_DATE.equals(expr)){
				return true;
			}else if(SYS_STARTROW.equals(expr)){
				return true;
			}else if(SYS_ENDROW.equals(expr)){
				return true;
			}else if(SYS_USERID.equals(expr)){
				return true;
			}else if(SYS_USERNAME.equals(expr)){
				return true;
			}else if(SYS_ORGID.equals(expr)){
				return true;
			}else if(SYS_ORGNAME.equals(expr)){
				return true;
			}else if(SYS_ROLEID.equals(expr)){
				return true;
			}else if(SYS_ROLENAME.equals(expr)){
				return true;
			}
			return false;
		}

		/**
		 * SQL字串(不含变量表达式)
		 * @param str
		 * @return
		 */
		public static boolean isSQLString(String str){
			if(null!=str&&!"".equals(str)&&str.indexOf(SYS_SQL)!=-1){
				if(isExpression(str)||str.indexOf("$C")!=-1){
					return false;
				}
				return true;
			}
			return false;
		}

		/**
		 * SQL字串(含变量表达式)
		 * @param str
		 * @return
		 */
		public static boolean isSQLVar(String str){
			if(null!=str&&!"".equals(str)&&str.indexOf(SYS_SQL)!=-1){
				if(isExpression(str)||str.indexOf("$C")!=-1){
					return true;
				}
				return false;
			}
			return false;
		}
	}
	/**
	 * 运算符号
	 */
	public static class operation {
		public final static char add='+';
		public final static char minus='-';
		public final static char multiply='*';
		public final static char division='/';
		public final static char mod='%';
		public final static char power='^';
		public final static char lbracket='(';
		public final static char rbracket=')';

		/**
		 * 包含检测
		 * @param symbol
		 * @return
		 */
		public static boolean contains(char symbol){
			boolean ret=false;
			switch(symbol)
			{
			case add:
			case minus:
			case multiply:
			case division:
			case mod:
			case power:
			case lbracket:
			case rbracket:
				ret=true;
				break;
			default:
				ret=false;
				break;
			}
			return ret;
		}

		/**
		 * 包含检测
		 * @param symbol
		 * @return
		 */
		public static boolean contains(String symbol){
			boolean ret=false;
			char[] symbols=symbol.toCharArray();
			for(int si=0;si<symbols.length;si++){
				switch(symbols[si])
				{
				case add:
				case minus:
				case multiply:
				case division:
				case mod:
				case power:
				case lbracket:
				case rbracket:
					ret=true;
					continue;
				default:
					ret=false;
					break;
				}
			}
			return ret;
		}
	}
}
