package com.sunsheen.hkbp.dataaccess.kettle;

import org.pentaho.di.core.KettleEnvironment;
import org.pentaho.di.core.exception.KettleException;
import org.pentaho.di.core.plugins.PluginFolder;
import org.pentaho.di.core.plugins.StepPluginType;
//import org.pentaho.di.core.plugins.PluginFolder;
//import org.pentaho.di.core.plugins.StepPluginType;


/**
 * Kettle数据接入工厂类
 * 
 * @author wangbiao
 * 2017-11-30 因暂未有解析xml需求，故暂时将初始化插件的代码注释掉
 */
public abstract class KettleDataAccessFactory implements IDataAccessFactory {

//	static {
//		try {
//			
//			StepPluginType.getInstance().getPluginFolders()
//					.add(new PluginFolder(getPath(), false, true));
//			
//			KettleEnvironment.init();
//		} catch (KettleException e) {
//			e.printStackTrace();
//		}
//	}
//
//	
//	private static String getPath() {
//
//		String path = new SecurityManager() {
//			public String getClassName() {
//				return getClassContext()[1].getName();
//			}
//		}.getClass().getResource("/").getPath()
//				.replace("/classes/", "/lib/kettle-gpload-plugin-7.1.0.0-12.jar");
//		return path;
//	}
	

}
