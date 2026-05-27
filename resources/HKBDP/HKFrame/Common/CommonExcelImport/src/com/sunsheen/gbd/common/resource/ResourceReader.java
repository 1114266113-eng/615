package com.sunsheen.gbd.common.resource;

import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.io.SAXReader;

/**
 * 资源Reader
 * @filename:
 * @filedescription:
 * @copyright:版权所有(C)2013-2050
 * @company:
 * @summary:
 * @othersummary:
 * @finisheddate:
 * @modifyrecords:
 * @version:1.0.0
 * @date:wugz/Feb 16, 2014
 */
public final class ResourceReader {
	private final static String WEBROOT="/WEB-INF/classes/";

	private ResourceReader(){
	}

	/**
	 * 读取XML文件并返回Document
	 * @param filePath 文件类路径(或者绝对路径)
	 * @return 配置文件的Document
	 */
	public static Document readXml(String filePath){
		System.out.println("文件地址"+filePath);
		if (null != filePath && !"".equals(filePath)) {
			try{
				/* xml资源对象(URL) */
				java.net.URL url=ResourceReader.class.getClassLoader().getResource(filePath);
				if(null!=url){
					SAXReader reader=new SAXReader();
					return reader.read(url);
				}
				/* xml文件对象(File) */
				java.io.File fi=new java.io.File(filePath);
				if(null!=fi&&fi.exists()){
					return readXml(fi);
				}
				/* xml文本(字符串) */
				// TODO
				throw new DocumentException("Destination resource not found...");
			}catch(DocumentException e){
				e.printStackTrace();
			}
		}
		return null;
	}

	/**
	 * 读取XML文件并返回Document
	 * @param file 文件对象
	 * @return 配置文件的Document
	 */
	public static Document readXml(java.io.File file){
		try{
			if(null!=file){
				SAXReader reader=new SAXReader();
				return reader.read(file);
			}
			throw new DocumentException("Destination resource not found...");
		}catch(DocumentException e){
			e.printStackTrace();
		}
		return null;
	}

	/**
	 * 获得资源相对路劲
	 * @param filePath 文件对象
	 * @return 文件相对路径
	 */
	public static String getRelativePath(java.io.File file){
		String path=file.getAbsolutePath().replace("\\","/");
		return path.substring(path.indexOf(WEBROOT)+WEBROOT.length());
	}
}
