package com.sunsheen.hkbp.rs.catalog.publish.factorys.Velocity;

import java.io.StringWriter;
import java.util.Properties;

import com.sunsheen.jfids.velocity.*;
import com.sunsheen.jfids.velocity.app.VelocityEngine;

public class Velocity {
	//根据参数调用VM模板并返回结果
	public static String getVmString(Object bean,String vmFile,String vmPath) throws Exception{
			
			VelocityContext velocityContext = new VelocityContext();
			velocityContext.put("VM", bean);
			
			Properties p = new Properties();
			p.setProperty(VelocityEngine.FILE_RESOURCE_LOADER_PATH, vmPath);
			StringWriter stringWriter = new StringWriter();
			VelocityEngine ve = new VelocityEngine();
			ve.init(p);
			Template template = ve.getTemplate(vmFile);
			template.merge(velocityContext, stringWriter);
			return stringWriter.toString();
		}
}
