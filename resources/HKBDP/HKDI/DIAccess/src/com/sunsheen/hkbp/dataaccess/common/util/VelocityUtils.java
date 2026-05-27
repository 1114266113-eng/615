package com.sunsheen.hkbp.dataaccess.common.util;

import java.io.InputStream;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Map;

import org.apache.commons.io.IOUtils;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.VelocityEngine;

/**
 * Velocity工具
 * 
 * @author caoliang
 *
 */
public class VelocityUtils {

	/**
	 * 解析文本
	 * 
	 * @param context 替换的内容
	 * @param content 文本
	 * @return
	 * @throws Exception 
	 */
	public static String parse(VelocityContext context, String content) throws Exception {
		if (content == null)
			return null;
		// 初始化并取得Velocity引擎
		VelocityEngine ve = new VelocityEngine();
		ve.init();
		StringWriter writer = new StringWriter();
		// 转换输出
		ve.evaluate(context, writer, "", content); // 关键方法
		return writer.toString();
	}

	/**
	 * 解析文本
	 * 
	 * @param context
	 * @param content
	 * @return
	 * @throws Exception 
	 */
	public static String parse(Map<String, Object> context, String content) throws Exception {
		return parse(new VelocityContext(context), content);
	}

	/**
	 * 解析输入流
	 * 
	 * @param context
	 * @param is
	 * @return
	 * @throws Exception 
	 */
	public static String parse(VelocityContext context, InputStream is) throws Exception {
		return parse(context, IOUtils.toString(is));
	}

	/**
	 * 解析输入流
	 * 
	 * @param context
	 * @param is
	 * @return
	 * @throws Exception 
	 */
	public static String parse(Map<String, Object> context, InputStream is) throws Exception {
		return parse(context, IOUtils.toString(is));
	}
	/**
	 * 解析输入流，无替换内容
	 * @throws Exception 
	 */
	public static String noReplaceParse(InputStream is) throws Exception{
		Map<String,Object> map = new HashMap<String,Object>();
		return parse(map, is);
	}
}
