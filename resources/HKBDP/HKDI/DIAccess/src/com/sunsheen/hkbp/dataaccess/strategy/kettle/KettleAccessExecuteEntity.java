package com.sunsheen.hkbp.dataaccess.strategy.kettle;

import java.io.File;
import java.io.FileWriter;
import java.io.InputStream;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Properties;

import org.apache.velocity.Template;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.VelocityEngine;

import com.sunsheen.hkbp.dataaccess.common.util.VelocityUtils;
import com.sunsheen.hkbp.dataaccess.kettle.exception.AccessException;
import com.sunsheen.hkbp.dataaccess.strategy.AccessExecuteEntity;

public class KettleAccessExecuteEntity extends AccessExecuteEntity {

	protected String executeVM = "";

	protected String storePath = "";

	/**
	 * 根据模版替换技术velocity替换内容，生成的字符串kettle可执行的vm文件
	 * 
	 * @param params
	 * @param vmName
	 * @return
	 * @throws Exception
	 */
	public String generateVM(HashMap params, InputStream is) throws Exception {
		// 根据模版替换技术velocity替换内容，生成字符串
		// templateFile是KETTLE需要的模板文件地址(VM文件)
		executeVM = VelocityUtils.parse(params, is);

		return executeVM;
	}

	/**
	 * 重载方法：根据模版替换技术velocity替换内容，生成的字符串kettle可执行的vm文件，并进行存储到制定的位置上
	 * 
	 * @param params
	 * @param vmName
	 * @return
	 * @throws Exception
	 */
	public String generateVM(HashMap params, InputStream is, String storePath)
			throws Exception {
		generateVM(params, is);
		this.storePath = storePath;
		File file = new File(this.storePath);
		// 如果文件夹不存在则创建
		if (!file.exists() && !file.isDirectory())
			file.mkdir();

		FileWriter fw = new FileWriter(file);
		fw.write(executeVM);
		fw.flush();
		fw.close();

		return executeVM;
	}
	
	public String generateVM(VelocityContext velocityContext,String vmFile,String vmPath) throws Exception{
		Properties p = new Properties();
		p.setProperty(VelocityEngine.FILE_RESOURCE_LOADER_PATH, vmPath);
		StringWriter stringWriter = new StringWriter();
		VelocityEngine ve = new VelocityEngine();
		ve.init(p);
		Template template = ve.getTemplate(vmFile);
		template.merge(velocityContext, stringWriter);
		return stringWriter.toString();
	}
	
	public String generateVM(VelocityContext velocityContext,String vmFile, String storePath,String vmPath) throws Exception {
		executeVM = generateVM(velocityContext,vmFile,vmPath);
		this.storePath = storePath;
		File file = new File(this.storePath);
		// 如果文件夹不存在则创建
		if(!file.getParentFile().exists()){
		    file.getParentFile().mkdirs();//创建文件夹
		}
		file.createNewFile();

		FileWriter fw = new FileWriter(file);
		fw.write(executeVM);
		fw.flush();
		fw.close();

		return executeVM;
	}
	
	/*//
	public String generateVMNEW(VelocityContext velocityContext,String vmFile, String storePath) throws Exception {
		System.out.println("------------------------------"+this.getClass().getResource("/"+vmFile).toString());
		executeVM = generateVM(velocityContext,vmFile,this.getClass().getResource("/"+vmFile).toString());
		this.storePath = storePath;
		File file = new File(this.storePath);
		// 如果文件夹不存在则创建
		if(!file.getParentFile().exists()){
		    file.getParentFile().mkdirs();//创建文件夹
		}
		file.createNewFile();

		FileWriter fw = new FileWriter(file);
		fw.write(executeVM);
		fw.flush();
		fw.close();

		return executeVM;
	}*/

	public String getExecutablePath() throws AccessException {
		System.out.println("storePath："+storePath);
		if (storePath == null || "".equals(storePath))
			throw new AccessException("没有kettle可以执行的路径");
		return storePath;
	}
}
