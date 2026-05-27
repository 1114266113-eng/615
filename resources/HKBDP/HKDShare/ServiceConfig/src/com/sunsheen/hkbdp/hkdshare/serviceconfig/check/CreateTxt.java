package com.sunsheen.hkbdp.hkdshare.serviceconfig.check;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

@Name("com.sunsheen.hkbdp.hkdshare.serviceconfig.check.CreateTxt")
public class CreateTxt {
	/*
	 * 生成服务检查的文档
	 */
	@WebRemote
	public Map<String, Object> createtxt(String data) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>(); 
		  FileOutputStream fop = null;
		  File file;
		  String uuid=UUID.randomUUID().toString().replace("-", "");
		  String filename=uuid+".txt";
		  try {
			String systemPath = this.getClass().getClassLoader().getResource(".").getPath();//查询JOBSS目录下的地址
			String filePath = systemPath+"servicecheck/"+filename;
			/*
			 * 判断文件夹是否存在
			 */
			File files =new File(systemPath+"servicecheck");    
			//如果文件夹不存在则创建    
			if  (!files .exists()  && !files .isDirectory())      
			{       
			    System.out.println("//不存在");  
			    files.mkdirs();    
			} else   
			{  
			    System.out.println("//目录存在");  
			}  
			/*
			 * 输出流写入数据
			 */
			file = new File(filePath);
			fop = new FileOutputStream(file);	  
			if (!file.exists()) {
			   file.createNewFile();
			}
			byte[] contentInBytes = data.getBytes();
			fop.write(contentInBytes);
			fop.flush();
			fop.close();
			ret.put("retcode", "1");
    		ret.put("retmsg", filename);
		  } catch (IOException e) {
			ret.put("retcode", "0");
			ret.put("retmsg", "写入文件失败");
			e.printStackTrace();
		  } finally {
		   try {
		    if (fop != null) {
		    ret.put("retcode", "1");
	    	ret.put("retmsg", filename);
		    fop.close();
		    }
		   } catch (IOException e) {
			ret.put("retcode", "0");
			ret.put("retmsg", "写入文件失败");
		    e.printStackTrace();
		   }
		  }
		  return ret;
		 }
	/*
	 * 学校项目生成文档
	 */
	@WebRemote
	public Map<String, Object> createServicetxt(String data,String name) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>(); 
		  FileOutputStream fop = null;
		  File file;
		  String filename=name+".txt";
		  try {
			String systemPath = this.getClass().getClassLoader().getResource(".").getPath();//查询JOBSS目录下的地址
			String filePath = systemPath+"shareservicetxt/"+filename;
			/*
			 * 判断文件夹是否存在
			 */
			File files =new File(systemPath+"shareservicetxt");    
			//如果文件夹不存在则创建    
			if  (!files .exists()  && !files .isDirectory())      
			{       
			    System.out.println("//不存在");  
			    files.mkdirs();    
			} else   
			{  
			    System.out.println("//目录存在");  
			}  
			/*
			 * 输出流写入数据
			 */
			file = new File(filePath);
			fop = new FileOutputStream(file);	  
			if (!file.exists()) {
			   file.createNewFile();
			}
			byte[] contentInBytes = data.getBytes();
			fop.write(contentInBytes);
			fop.flush();
			fop.close();
			ret.put("retcode", "1");
    		ret.put("retmsg", filename);
		  } catch (IOException e) {
			ret.put("retcode", "0");
			ret.put("retmsg", "写入文件失败");
			e.printStackTrace();
		  } finally {
		   try {
		    if (fop != null) {
		    ret.put("retcode", "1");
	    	ret.put("retmsg", filename);
		    fop.close();
		    }
		   } catch (IOException e) {
			ret.put("retcode", "0");
			ret.put("retmsg", "写入文件失败");
		    e.printStackTrace();
		   }
		  }
		  return ret;
		 }
}
