package com.sunsheen.jfids.common.commonexcel.util;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;

import com.sunsheen.jfids.common.commonexcel.tools.ExcelTools;

public class ExcelToolsUtil {
	/**
	 * 通过模版传递参数获取excel输出流
	 * @param is
	 * @param os
	 * @param params
	 * @throws Exception
	 */
	public void getExcepOSByModel(InputStream is,OutputStream os,Map params) throws Exception{
		ExcelTools et = new ExcelTools();
		et.getOSByExcelModel(is, os, params);
	}
}
