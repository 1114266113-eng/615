package com.sunsheen.jfids.bigdata.hkdi.ssdi.mongo;

import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.pentaho.di.core.KettleEnvironment;
import org.pentaho.di.core.plugins.PluginFolder;
import org.pentaho.di.core.plugins.StepPluginType;
import org.pentaho.di.trans.Trans;
import org.pentaho.di.trans.TransMeta;

 


import com.sunsheen.hearken.common.config.VelocityUtil;
import com.sunsheen.jfids.system.config.Configs;

public class MongoDI {
	
	private static final String vmFilePath;
	private static final String vmPath;
//	private static String output;
	
	static{
		String root = MongoDI.class.getResource("").getPath();
		vmPath = root;
		vmFilePath = "MONGO_IN_ZLDATA.vm";
//		output =   root + "/MONGODB_IN_ALLDATA.ktr";
	}

	
	/*public static void main(String[] args) {
		trans("G:/MONGODB_IN_ALLDATA.ktr");
	}*/
	
	public static boolean execute(Map<String,Object> dataMap,String configId) {
		  String vmString = "";
	        try{
	            vmString = VelocityUtil.getVmString(dataMap,vmFilePath,vmPath);//该方法返回的字符串
	            String output = vmPath +"/"+configId+".ktr";
	            strToFile(vmString, output);
	            trans(output);
	        }catch(Exception e){
	            e.printStackTrace();
	            return false;
	        }
	        return true;
	}
	
	 private static File strToFile(String data, String file) {
			File f = new File(file);
			if (!f.getParentFile().exists())
				f.getParentFile().mkdirs();
			try (FileWriter fw = new FileWriter(f)) {
				fw.write(data);
				fw.flush();
				fw.close();
			} catch (Exception e) {
				e.printStackTrace();
			}
			return f;
		}
	
	private static void trans(String filePath) {
		System.out.println("进入>>>>>>>>>>>>");
		try{
			TransMeta transMeta = new TransMeta(filePath);
			Trans trans = new Trans(transMeta);
			trans.execute(null); // You can pass arguments instead of null.
			trans.waitUntilFinished();
			if (trans.getErrors() > 0) {
				throw new RuntimeException(
						"There were errors during transformation execution.");
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		System.out.println("over");
		
	}

}
