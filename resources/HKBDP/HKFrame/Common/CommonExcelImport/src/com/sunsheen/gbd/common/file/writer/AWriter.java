package com.sunsheen.gbd.common.file.writer;

/**
 * 输入输出流基础抽象类,所有输入输出流的基类
 * @author wugz
 */
public abstract class AWriter {
	/**
	 * 默认使用缓冲区的大小
	 */
	protected static final short BUFFERSIZE=1024;
	/**
	 * 实际缓冲区的长度
	 */
	protected static short ACTUALSIZE=0;
	/**
	 * 文本文件结尾标志(end of file)
	 */
	protected static final short EOF=-1;
	/**
	 * 回车(return)
	 */
	protected static final short ENTER=13;
	/**
	 * 换行(end of line:line feedback)
	 */
	protected static final short ENDL=10;

	/**
	 * 获得操作系统的换行符
	 * @return
	 */
	protected String getLineSeperator(){
		String lineSeperator=null;
		String osname=System.getProperty("os.name").toLowerCase();
		if(null!=osname&&osname.startsWith("unix")){
			// unix
			lineSeperator="\n";
		}else if(null!=osname&&osname.startsWith("linux")){
			// linux
			lineSeperator="\n";
		}else{
			// 默认全部为windows
			lineSeperator="\r\n";
		}
		return lineSeperator;
	}
}
