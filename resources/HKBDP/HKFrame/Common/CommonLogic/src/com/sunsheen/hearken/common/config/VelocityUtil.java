package com.sunsheen.hearken.common.config;

import java.io.StringWriter;
import java.util.Properties;

import com.sunsheen.jfids.velocity.Template;
import com.sunsheen.jfids.velocity.VelocityContext;
import com.sunsheen.jfids.velocity.app.VelocityEngine;

public class VelocityUtil {
	public static String getVmString(Object bean,String vmFile,String vmPath) throws Exception{
		System.out.println("vmPath="+vmPath);
		VelocityContext velocityContext = new VelocityContext();
		velocityContext.put("config", bean);
		Properties p = new Properties();
		p.setProperty(VelocityEngine.FILE_RESOURCE_LOADER_PATH, vmPath);
		p.setProperty(VelocityEngine.INPUT_ENCODING, "UTF-8");
        p.setProperty(VelocityEngine.OUTPUT_ENCODING, "UTF-8");
		StringWriter stringWriter = new StringWriter();
		VelocityEngine ve = new VelocityEngine();
		ve.init(p);
		Template template = ve.getTemplate(vmFile);
		template.merge(velocityContext, stringWriter);
		return stringWriter.toString();
	}
}
