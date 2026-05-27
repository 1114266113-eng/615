package com.sunsheen.hearken.common.updaterecord;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.var.ReturnMsg;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Name("com.sunsheen.hearken.common.updaterecord.SystemUpdateRecord")
public class SystemUpdateRecord {
	
	private static Logger logger = LoggerFactory.getLogger(SystemUpdateRecord.class);
	@WebRemote
	public Map<String, Object> getUpdateMsg() throws Exception{
		Map<String, Object> retMsg = new HashMap<String, Object>();
		try {
			
			retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMsg.put("retmsg", "查询成功！");
			retMsg.put("retData", getStringFromFile(getPath()+"updateRecord.txt"));
		} catch (Exception e) {
			logger.error("查询更新日志出错。。。");
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "查询失败！"+e.getMessage());
			return retMsg;
		}finally{
			//session.close();
		}
		
		return retMsg;
	}
	
	public String getStringFromFile(String filePath) throws Exception{
		
		FileInputStream fis = null;
		InputStreamReader isr = null;
		BufferedReader br = null; //用于包装InputStreamReader,提高处理性能。因为BufferedReader有缓冲的，而InputStreamReader没有。
		StringBuilder sb = new StringBuilder();
		try {
			
			String str = "";
			fis = new FileInputStream(filePath);// FileInputStream
			// 从文件系统中的某个文件中获取字节
			isr = new InputStreamReader(fis);// InputStreamReader 是字节流通向字符流的桥梁,
			br = new BufferedReader(isr);// 从字符输入流中读取文件中的内容,封装了一个new InputStreamReader的对象
			while ((str = br.readLine()) != null) {
				sb.append(str).append("\n");
			}
		} catch (Exception e) {
			throw e;
		}  finally {
			try {
				br.close();
				isr.close();
				fis.close();
				// 关闭的时候最好按照先后顺序关闭最后开的先关闭所以先关s,再关n,最后关m
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		return sb.toString();
	}
	
	public String getPath(){
		
		String root = this.getClass().getResource("").getPath();
		String os = System.getProperty("os.name"); 
		if(os.toLowerCase().startsWith("win")){ 
			root = root.substring(1,root.indexOf("/classes/")) +"/classes/";
		}else{
			root = root.substring(0,root.indexOf("/classes/")) +"/classes/";
		}
		return root;
	}
}
