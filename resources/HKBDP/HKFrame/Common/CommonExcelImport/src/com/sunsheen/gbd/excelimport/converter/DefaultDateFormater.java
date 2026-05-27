package com.sunsheen.gbd.excelimport.converter;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
public class DefaultDateFormater implements DateFormater {
	private static DefaultDateFormater formater=new DefaultDateFormater();

	private DefaultDateFormater(){
	}

	public boolean validate(String format){
		if(null!=format&&!"".equals(format)&&!"".equals(format.trim())){
			String regex="[Y]?[-/]?[m]?[-/]?[d]?[\\s]?[H]?[:]?[i]?[:]?[s]?[\\.]?[S]?";
			Matcher match=Pattern.compile(regex).matcher(format);
			if(match.matches()){
				return true;
			}
		}
		return false;
	}

	/**
	 * 获得java格式化字串
	 * @param format
	 * @return
	 */
	public static String getDateFormater(String format){
		if(formater.validate(format)){
			StringBuffer buffer=new StringBuffer();
			for(int i=0;i<format.length();i++){
				String chr=String.valueOf(format.charAt(i));
				if(DateFormater.year.defaults.equals(chr)){
					buffer.append(DateFormater.year.javas);
				}else if(DateFormater.month.defaults.equals(chr)){
					buffer.append(DateFormater.month.javas);
				}else if(DateFormater.day.defaults.equals(chr)){
					buffer.append(DateFormater.day.javas);
				}else if(DateFormater.hour.defaults.equals(chr)){
					buffer.append(DateFormater.hour.javas);
				}else if(DateFormater.minute.defaults.equals(chr)){
					buffer.append(DateFormater.minute.javas);
				}else if(DateFormater.second.defaults.equals(chr)){
					buffer.append(DateFormater.second.javas);
				}else if(DateFormater.millisecond.defaults.equals(chr)){
					buffer.append(DateFormater.millisecond.javas);
				}else{
					buffer.append(chr);
				}
			}
			return buffer.toString();
		}
		return "";
	}

	public static void main(String[] args){
		DefaultDateFormater format=new DefaultDateFormater();
		System.out.println(format.validate("Y/m/d H:i:s.S"));
		System.out.println(DefaultDateFormater.getDateFormater("Y/m/d H:i:s.S"));
	}
}
