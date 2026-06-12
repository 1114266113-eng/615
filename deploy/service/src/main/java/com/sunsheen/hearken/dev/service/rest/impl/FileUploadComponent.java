package com.sunsheen.hearken.dev.service.rest.impl;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.core.ReturnMap;
import com.sunsheen.jfids.system.bizass.port.IDataPort;


/**
 * 文件上传构件
 */
@Service("FileUploadComponent")
@BixComponentPackage(dirname = "system/file", type = "SYSTEM")
public class FileUploadComponent extends ABaseComponent {
	private static final Logger logger = LoggerFactory.getLogger(FileUploadComponent.class);
    
    @Autowired
    @Qualifier("DaoEngine")
    IDataPort daoEngineComponent;
    

    @Override
    @WebRemote
    @Component(name = "FileUploadComponent", memo = "文件上传构件",type = "data")
    @Params({
            @ParamItem(type = "java.util.Map", name = "data", comment = "包含两个参数，dataId,saveType为1(服务器名称随机)或2(保持本地名称)，默认为1"),
            @ParamItem(type = "java.util.List", name = "files", comment = "上传的文件")})
    @Returns({@ReturnItem(type = "java.lang.String", name = "fileName", comment = "文件本地名称"),
    	@ReturnItem(type = "java.lang.String", name = "serverName", comment = "服务器名称"),
    @ReturnItem(type = "java.lang.String", name = "dataId", comment = "传入的dataId"),
    @ReturnItem(type = "java.lang.String", name = "path", comment = "文件路径"),
    @ReturnItem(type = "java.lang.String", name = "fileMsg", comment = "文件信息集合"),
    @ReturnItem(type = "double", name = "size", comment = "文件大小，单位MB")})
    public Object run(Map param) {
    	Object data = this.getCallParam(param, "data");
    	Map<String, Object> dataMap = new HashMap<>();
    	if(data!=null) {
    		if(data instanceof Map) {
    			dataMap.putAll((Map)data);
    		}else {
    			logger.error("参数data类型错误，应当为Map，且包含dataId");
    		}
    	}else {
    		dataMap.putAll(param);
    	}
    	if(dataMap.get("dataId")==null) {
    		System.out.println("dataId不能为空");
    		throw new RuntimeException("dataId不能为空");
    	}
    	String dataId = dataMap.get("dataId").toString();
    	String saveType = dataMap.get("saveType")==null?"1":dataMap.get("saveType").toString();
    	
    	Object urlText =  daoEngineComponent.executeFunc("getText",dataMap);
    	if(urlText.toString().trim().length()==0) {
    		logger.error(String.format("%s对应的目录为空", dataId));
    		return new ArrayList<>();
    	}
    	List<MultipartFile> files = (List<MultipartFile>)this.getCallParam(param, "files");
    	try {
    		List<ReturnMap> rets = new ArrayList<ReturnMap>();
	    	for(MultipartFile file:files) {
	    		// 获取文件名
	            String fileName = file.getOriginalFilename();
	            String serverName = fileName;
	            if(saveType.equals("1")) {
	    			serverName = UUID.randomUUID().toString().replaceAll("-", "") + "." + fileName.substring(fileName.lastIndexOf(".") + 1);
	    		}
	            // 构建存储路径
	            File dest = new File(urlText.toString() + File.separator + serverName);
	            // 确保目录存在
	            dest.getParentFile().mkdirs();
	            Path p = dest.toPath();
	            logger.info(p.toString());
	            file.transferTo(p);
	            String fileMsg = p.toString().replaceAll("\\\\", "/") + "|" + fileName;
	            //文件大小
	            long sizeBytes = file.getSize(); // 单位：字节
	            double sizeMB = (double) sizeBytes / (1024 * 1024); // 转为 MB
	            rets.add(this.setReturns(fileName,serverName,dataId,urlText.toString().trim(),fileMsg,sizeMB));
			}
	    	if(rets.size()==1) {
	    		return rets.get(0);
	    	}
	    	return rets;
    	} catch (IllegalStateException e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
			logger.error("",e);
			throw new RuntimeException(e);
		} catch (IOException e) {
			logger.error("io异常",e);
			// TODO 自动生成的 catch 块
			e.printStackTrace();
			throw new RuntimeException(e);
		}
    }
}
