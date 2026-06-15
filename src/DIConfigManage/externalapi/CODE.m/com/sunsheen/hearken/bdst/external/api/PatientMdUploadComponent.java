package com.sunsheen.hearken.bdst.external.api;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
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
 * 患者文件md上传构件
 */
@Service("com.sunsheen.hearken.bdst.external.api.PatientMdUploadComponent")
@BixComponentPackage(dirname = "system/file", type = "SYSTEM")
public class PatientMdUploadComponent extends ABaseComponent {
	private static final Logger logger = LoggerFactory.getLogger(PatientMdUploadComponent.class);
    
	// @Autowired
    // @Qualifier("GetDatabaseConnectionByIdComponent")
    // IDataPort connectionById;

	@Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

	@Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote
    @Component(name = "PatientMdUploadComponent", memo = "患者文件md上传构件",type = "data")
    @Params({
		@ParamItem(type = "java.util.Map", name = "data", comment = "文件信息,patient_id，patient_name"),
            @ParamItem(type = "java.util.List", name = "files", comment = "上传的文件")})
    @Returns({
    @ReturnItem(type = "double", name = "size", comment = "文件大小，单位MB")})
    public Object run(Map param) {
    	Map data = (Map)this.getCallParam(param, "data");   	   	

    	List<MultipartFile> files = (List<MultipartFile>)this.getCallParam(param, "files");
    	try {
			MultipartFile file = files.get(0);
	    	String file_name = file.getOriginalFilename();
	    	String patient_id = (String) data.get("patient_id");
	    	String patient_name = (String) data.get("patient_name");
	    	
			Map pa = new HashMap<>();
			pa.put("patient_id", patient_id);
			pa.put("dataId", "PatientData.selectmd");
			List<Map<String, Object>> result = (List<Map<String, Object>>)queryDataForList.run(pa);
			// 读取文件内容为字节数组
			byte[] fileBytes = file.getBytes();
			Map dataMap = new HashMap<>();
			dataMap.put("patient_id", patient_id);
			dataMap.put("patient_name", patient_name);
			dataMap.put("file_name", file_name);
			dataMap.put("patient_md", fileBytes);
	    	if(result.isEmpty()){
				pa.put("dataId", "PatientData.insertmd");
				pa.put("data", dataMap);
				saveData.run(pa);
			}else{
				pa.put("dataId", "PatientData.updatemd");
				dataMap.put("id", result.get(0).get("id").toString());
				pa.put("data", dataMap);
				saveData.run(pa);
			}	    	
	    	logger.info("文件回传成功：{}，患者ID：{}，文件大小：{} bytes", file_name, patient_id, fileBytes.length);
			return "文件回传成功";
    	} catch (Exception e) {
			e.printStackTrace();
			logger.error("文件回传失败", e);
			throw new RuntimeException("文件回传失败：" + e.getMessage(), e);
		} 
    }

	// private void xx(){
	// 	Map data = (Map)this.getCallParam(param, "data");   	   	

	// 	//正式库使用16
    //     Map<String, Object> connResult = (Map<String, Object>) connectionById.run("10");
    //     Connection connection = (Connection) connResult.get("connection");

    // 	List<MultipartFile> files = (List<MultipartFile>)this.getCallParam(param, "files");
    // 	try {
	// 		MultipartFile file = files.get(0);
	//     	String file_name = file.getOriginalFilename();
	//     	String patient_id = (String) data.get("patient_id");
	//     	String patient_name = (String) data.get("patient_name");
	    	
	// 		String selectSql = "select * from cwaiads_patient_result where patient_id=?";
	// 		List<Map<String, Object>> result = PatientUtil.createQueryResult(connection, selectSql, patient_id);
	// 		// 读取文件内容为字节数组
	// 		byte[] fileBytes = file.getBytes();
	//     	if(!result.isEmpty()){
	// 			String excuteSql = "update cwaiads_patient_result set patient_md=?,file_name=?,patient_name=? where id=?";
	// 			// 使用PreparedStatement执行更新
	// 			try (PreparedStatement pstmt = connection.prepareStatement(excuteSql)) {
	// 				pstmt.setBytes(1, fileBytes);
	// 				pstmt.setString(2, file_name);
	// 				pstmt.setString(3, patient_name);
	// 				pstmt.setString(4, result.get(0).get("id").toString());
	// 				pstmt.executeUpdate();
	// 			}
	// 		}else{
	// 			String excuteSql = "insert into cwaiads_patient_result (id,patient_id, patient_name, file_name, patient_md, createtime) values (?,?, ?, ?, ?, now())";
	// 			// 使用PreparedStatement执行插入
	// 			try (PreparedStatement pstmt = connection.prepareStatement(excuteSql)) {
	// 				pstmt.setString(1, UUID.randomUUID().toString().replaceAll("-", ""));
	// 				pstmt.setString(2, patient_id);
	// 				pstmt.setString(3, patient_name);
	// 				pstmt.setString(4, file_name);
	// 				pstmt.setBytes(5, fileBytes);
	// 				pstmt.executeUpdate();
	// 			}
	// 		}	    	
	//     	logger.info("文件回传成功：{}，患者ID：{}，文件大小：{} bytes", file_name, patient_id, fileBytes.length);
	// 		return "文件回传成功";
    // 	} catch (Exception e) {
	// 		e.printStackTrace();
	// 		logger.error("文件回传失败", e);
	// 		throw new RuntimeException("文件回传失败：" + e.getMessage(), e);
	// 	} 
	// }
}
