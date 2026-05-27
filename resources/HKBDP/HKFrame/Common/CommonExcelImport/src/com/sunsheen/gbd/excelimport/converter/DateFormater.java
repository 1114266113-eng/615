package com.sunsheen.gbd.excelimport.converter;

/**
 * 日期格式化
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
public interface DateFormater {
	/**
	 * 判断日期格式是否有效
	 * @param format
	 * @return
	 */
	public boolean validate(String format);

	public class year {
		public final static String defaults="Y";
		public final static String javas="yyyy";
	}
	public class month {
		public final static String defaults="m";
		public final static String javas="MM";
	}
	public class day {
		public final static String defaults="d";
		public final static String javas="dd";
	}
	public class hour {
		public final static String defaults="H";
		public final static String javas="HH";
	}
	public class minute {
		public final static String defaults="i";
		public final static String javas="mm";
	}
	public class second {
		public final static String defaults="s";
		public final static String javas="ss";
	}
	public class millisecond {
		public final static String defaults="S";
		public final static String javas="SSS";
	}
	/**
	 * 日期时间分割符号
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
	public class separator {
		// 年月日分割符号
		public final static String minus="-";
		// 年月日分割符号
		public final static String backslash="/";
		// 时分秒分割符号
		public final static String colon=":";
		// 毫秒分割符
		public final static String dot=".";
	}
}
