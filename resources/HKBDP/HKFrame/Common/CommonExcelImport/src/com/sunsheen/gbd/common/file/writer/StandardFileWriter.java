package com.sunsheen.gbd.common.file.writer;

import java.io.BufferedWriter;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.UnsupportedEncodingException;


/**
 * 带编码的文件writer(可以设置文件编码)
 * @filename:
 * @filedescription:
 * @copyright:版权所有(C)2009-2015
 * @company:
 * @summary:
 * @othersummary:
 * @finisheddate:
 * @modifyrecords:
 * @version:1.0.0
 * @date:wugz/Mar 28, 2012
 */
public class StandardFileWriter extends AWriter {
	protected BufferedWriter writer;
	protected String filename;
	protected String charset;
	protected static StandardFileWriter instance=null;

	/**
	 * 不带参数的构造函数
	 */
	private StandardFileWriter(){
	}

	/**
	 * 构造函数
	 * @param filename 文件名
	 * @param charset 编码
	 * @throws UnsupportedEncodingException
	 * @throws FileNotFoundException
	 */
	private StandardFileWriter(String filename,String charset) throws UnsupportedEncodingException,FileNotFoundException{
		this.writer=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(filename),charset));
		this.filename=filename;
		this.charset=charset;
	}

	/**
	 * 打开文件(文件不存在则新建)
	 * @param filename 文件名
	 * @param charset 编码
	 * @return
	 * @throws IOException
	 */
	public static StandardFileWriter openFile(String filename,String charset) throws IOException{
		if(null!=instance){
			instance.writer.close();
			instance.writer=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(filename),charset));
			instance.filename=filename;
			instance.charset=charset;
			return instance;
		}else{
			instance=new StandardFileWriter(filename,charset);
		}
		return instance;
	}

	/**
	 * 关闭文件
	 * @throws IOException
	 */
	public void closeFile() throws IOException{
		if(null!=instance){
			instance.writer.close();
			instance=null;
		}
	}

	/**
	 * 写数据的方法
	 * @param line 文字行
	 * @throws IOException
	 */
	public void writeLine(String line) throws IOException{
		this.writer.write(line+this.getLineSeperator());
	}
}
