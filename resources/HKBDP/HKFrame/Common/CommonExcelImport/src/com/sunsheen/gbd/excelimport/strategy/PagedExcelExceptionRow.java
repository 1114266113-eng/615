package com.sunsheen.gbd.excelimport.strategy;

/**
 * 导入异常信息
 * @filename:
 * @filedescription:
 * @copyright:版权所有(C)2009-2050
 * @company:成都淞幸科技有限责任公司
 * @summary:
 * @othersummary:
 * @finisheddate:
 * @modifyrecords:
 * @version:1.0.0
 * @date:wugz/2015-3-2
 */
 
public final class PagedExcelExceptionRow {
	protected long rowNo=-1;
	protected String message=null;
	protected Object data=null;

	public long getRowNo(){
		return rowNo;
	}

	public String getMessage(){
		return message;
	}

	public Object getData(){
		return data;
	}

	/**
	 * 构造函数
	 * @param rowNo 异常行号
	 * @param message 异常信息
	 * @param data 异常数据
	 */
	public PagedExcelExceptionRow(long rowNo,String message,Object data){
		this.rowNo=rowNo;
		this.message=message;
		this.data=data;
	}
}
