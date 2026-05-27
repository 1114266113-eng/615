package com.sunsheen.khbdp.controller;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.hkbp.commmon.hdfs.tools.CommonHdfs;
import com.sunsheen.jfids.system.config.Configs;

@Name("com.sunsheen.hkbdp.HdfsDealController")
public class HdfsDealController {
	
	@WebRemote
	public static Map<String,Object> mkFile(Map<String,String> dataMap){
		Map<String,Object> retMap = new HashMap<>();
		String parent = dataMap.get("parent");
		String file = dataMap.get("file");
		String path = parent+File.separator+file;
		System.out.println("新建path:" + path);
		boolean flag = CommonHdfs.mkdir(path);
		if(flag){
			retMap.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMap.put("retmsg", "添加成功！");
		}else{
			retMap.put("retcode", ReturnMsg.FAIL_CODE);
			retMap.put("retmsg", "添加失败！");
		}
		return  retMap;
	}
	@WebRemote
	public static Map<String,Object> update(Map<String,String> dataMap){
		Map<String,Object> retMap = new HashMap<>();
		String path = dataMap.get("path");
		String file = dataMap.get("file");
		String dir =  dataMap.get("parent");
		String dest = dir + File.separator + file;
		System.out.println("新建path:" + path);
		boolean flag = CommonHdfs.renamedir(path, dest);
		if(flag){
			retMap.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMap.put("retmsg", "修改成功！");
		}else{
			retMap.put("retcode", ReturnMsg.FAIL_CODE);
			retMap.put("retmsg", "修改失败！");
		}
		return  retMap;
	}
	@WebRemote
	public static Map<String,Object> isDir(Map<String,String> dataMap){
		Map<String,Object> retMap = new HashMap<>();
		String path = dataMap.get("parent");
		boolean flag = CommonHdfs.isDir(path);
		if(flag){
			retMap.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMap.put("retmsg", "成功！");
		}else{
			retMap.put("retcode", ReturnMsg.FAIL_CODE);
			retMap.put("retmsg", "失败！");
		}
		return retMap;
	}
	@WebRemote
	public static Map<String,Object> delFile(Map<String,String> dataMap){
		Map<String,Object> retMap = new HashMap<>();
		String path = dataMap.get("path");
		System.out.println("删除的路径： " + path);
		boolean flag = CommonHdfs.delFile(path);
		if(flag){
			retMap.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMap.put("retmsg", "删除成功！");
		}else{
			retMap.put("retcode", ReturnMsg.FAIL_CODE);
			retMap.put("retmsg", "删除失败！");
		}
		return  retMap;
	}
	
	 @WebRemote
	public static Map<String,Object> upload(Map<String,Object> dataMap){
		Map<String,Object> retMap = new HashMap<>();
		List<Map<String,String>> dataList = (List<Map<String, String>>) dataMap.get("data"); 
		String dir = Configs.configMapping.get("Hadoop.uploadPath").toString();
		String hdfsRoot = (String) dataMap.get("parent"); 
		int success = 0; 
		for(Map<String,String> map : dataList){
			String remoteName = dir+File.separator+map.get("remoteName");
			String hdfsname = hdfsRoot+File.separator+map.get("localName");
			if(map.get("remoteName")==null||map.get("remoteName").equals("null")){
				retMap.put("retcode", ReturnMsg.FAIL_CODE);
				retMap.put("retmsg", "上传失败！");
				return retMap;
			}
			System.out.println("文件上传： " + hdfsname + "      " + remoteName);
			boolean status = CommonHdfs.uploadFile(hdfsname, remoteName);
			if(status){
				success++;
			}
			new File(remoteName).deleteOnExit();
		}
		if(success>0){
			retMap.put("retcode", ReturnMsg.SUCCESS_CODE);
			retMap.put("retmsg", "上传成功！");
		}else{
			retMap.put("retcode", ReturnMsg.FAIL_CODE);
			retMap.put("retmsg", "上传失败！");
		}
		return  retMap;
	}

}
