package com.sunsheen.gbd.excelimport.strategy;

import java.util.ArrayList;
import java.util.List;

import com.sunsheen.gbd.common.file.writer.StandardFileWriter;


/**
 * 导入结果收集器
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
 
public final class PagedExcelResultCollector {
	/**
	 * 构造函数
	 * @param importId
	 */
	public PagedExcelResultCollector(String importId){
		this.importId=importId;
	}

	// 导入标识
	private String importId=null;
	// 导入配置
	private String collect=null;
	private String directory="../server";
	private String log=null;
	// 导入汇总
	private boolean success=false;
	private int totalRow=0;
	private int successRow=0;
	private int failureRow=0;
	private StandardFileWriter file=null;
	private List<PagedExcelExceptionRow> exceptionList=new ArrayList<PagedExcelExceptionRow>();

	/**
	 * 导入结果
	 * @return
	 */
	public boolean isSuccess(){
		System.out.println("成功行数："+(this.successRow-2)+"     总行数："+(this.totalRow-2));
		this.success=(this.successRow==this.totalRow) ? true : false;
		return success;
	}

	/**
	 * 导入总行数
	 * @return
	 */
	public int getTotalRow(){
		return totalRow;
	}

	/**
	 * 导入成功的行数
	 * @return
	 */
	public int getSuccessRow(){
		return successRow;
	}

	/**
	 * 导入失败的行数
	 * @return
	 */
	public int getFailureRow(){
		return failureRow;
	}

	/**
	 * 返回日志文件路径
	 * @return
	 *//*
	public String getLog(){
		return log;
	}

	*//**
	 * 打开日志
	 * @return
	 *//*
	public boolean openLog(){
		boolean ret=false;
		try{
			System.out.println("this directory---"+this.directory);
			File dir=new File("../server");
			if(!dir.exists()){
				dir.mkdirs();
			}
			file=StandardFileWriter.openFile("../server"+File.separator+this.log,Resource.charset.utf_8);
			ret=true;
		}catch(IOException e){
			e.printStackTrace();
			ret=false;
		}
		return ret;
	}

	*//**
	 * 关闭日志
	 * @return
	 *//*
	public boolean closeLog(){
		boolean ret=false;
		try{
			this.file.closeFile();
			ret=true;
		}catch(IOException e){
			e.printStackTrace();
			ret=false;
		}
		return ret;
	}

	*//**
	 * 添加普通日志
	 * @param info
	 * @return
	 *//*
	public String addLog(String info){
		try{
			this.file.writeLine(info);
		}catch(IOException e){
			e.printStackTrace();
		}
		return info;
	}

	*//**
	 * 添加异常日志
	 * @param row
	 * @param message
	 * @param data
	 * @return
	 *//*
	public String addExceptionLog(int row,Object message,Object data){
		String info="\tRow:"+row+", Message:"+message+", Data:"+data;
		try{
			this.file.writeLine(info);
			failureRow+=1;
		}catch(IOException e){
			e.printStackTrace();
		}
		return info;
	}*/

	/**
	 * 导入异常登记
	 * @param info 异常信息
	 */
	public void addException(PagedExcelExceptionRow info){
		exceptionList.add(info);
		failureRow+=1;
	}

	/**
	 * 返回异常列表
	 * @return
	 */
	public List<PagedExcelExceptionRow> getExceptionList(){
		return exceptionList;
	}

	public String getCollect(){
		return collect;
	}

	public String getDirectory(){
		return directory;
	}

	public void setCollect(String collect){
		this.collect=collect;
	}

	public void setDirectory(String directory){
		this.directory=directory;
		//this.log=this.importId+"_"+Resource.getResourceTimestamp()+".log";
	}

	public void setTotalRow(int totalRow){
		this.totalRow=totalRow;
		//this.addLog("\tTotal rows     : "+this.totalRow);
	}

	public void setSuccessRow(){
		this.successRow=this.totalRow-this.failureRow;
		//this.addLog("\tSuccess rows   : "+this.successRow);
	}

	public void setFailureRow(int failureRow){
		this.failureRow=failureRow;
		//this.addLog("\tFailure rows   : "+this.failureRow);
	}

	public void setTimeconsuming(double times){
		//this.addLog("\tTime consuming : "+times+" seconds");
	}
	public void initTotalRow(int successRow){
		this.successRow=successRow;
	}
	
	public void initSuccessRow(int successRow){
		this.successRow=successRow;
	}

	public void initFailureRow(int failureRow){
		this.failureRow=failureRow;
	}
}
