package com.sunsheen.jfids.hkdi.service;

import java.util.ArrayList;
import java.util.List;

import javax.servlet.http.HttpServlet;

import org.pentaho.di.core.KettleEnvironment;
import org.pentaho.di.core.plugins.PluginFolder;
import org.pentaho.di.core.plugins.StepPluginType;

import com.sunsheen.jfids.system.config.Configs;


public class HKDIService extends HttpServlet{
	

	/**
	 * 
	 */
	private static final long serialVersionUID = 6039935500597234133L;

	public void init(){
		try {
			String root = this.getClass().getResource("").getPath();
			String os = System.getProperty("os.name"); 
			if(os.toLowerCase().startsWith("win")){ 
				root = root.substring(1,root.indexOf("/classes/"));
			}else{
				root = root.substring(0,root.indexOf("/classes/"));
			}
			
			//初始化kettle
			String plugins = Configs.get("DataInConfigs.pluginPath");
			plugins = plugins.replaceAll("(\\r\\n|\\r|\\n|\\n\\r)", "");
			List<PluginFolder> pluginList = new ArrayList<>();
			for(String plugin : plugins.split(";")) {
				System.out.println("pliugins:" +root+plugin);
				if (plugin.trim().length() > 0)
					pluginList.add(new PluginFolder(root+plugin,false,true));
			}
//			pluginList.add(new PluginFolder("F:/kettle/pdi-ce-7.1.0.0-12/data-integration/plugins/kettle-gpload-plugin/kettle-gpload-plugin-7.1.0.0-12.jar",false,true));
//			plugins.add(new PluginFolder("F:/kettle/pdi-ce-7.1.0.0-12/data-integration/plugins/kettle-xml-plugin/kettle-xml-plugin-7.1.0.0-12.jar",false,true));
//			list.add(new PluginFolder("F:\\kettle\\pdi-ce-7.1.0.0-12\\data-integration\\system\\karaf\\system\\pentaho\\pentaho-mongo-utils\\7.1.0.0-12\\pentaho-mongo-utils-7.1.0.0-12.jar",false,true));
//			pluginList.add(new PluginFolder("F:\\kettle\\pdi-ce-7.1.0.0-12\\data-integration\\system\\karaf\\system\\pentaho\\pentaho-mongodb-plugin\\7.1.0.0-12\\pentaho-mongodb-plugin-7.1.0.0-12.jar",false,true));
			StepPluginType.getInstance().getPluginFolders().addAll(pluginList);
			KettleEnvironment.init(); 
			System.out.println("-----------------init kettleconfig successfully！----------------------");
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}
