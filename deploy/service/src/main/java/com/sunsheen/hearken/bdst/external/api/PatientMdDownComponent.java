package com.sunsheen.hearken.bdst.external.api;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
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
 * 患者文件md下载构件
 */
@Service("com.sunsheen.hearken.bdst.external.api.PatientMdDownComponent")
@BixComponentPackage(dirname = "system/file", type = "SYSTEM")
public class PatientMdDownComponent extends ABaseComponent {
	private static final Logger logger = LoggerFactory.getLogger(PatientMdDownComponent.class);
    
	@Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort connectionById;

    @Override
    @WebRemote
    @Component(name = "PatientMdDownComponent", memo = "患者文件md下载构件",type = "data")
    @Params({
		@ParamItem(type = "String", name = "patient_id", comment = "病人记录ID")})
    @Returns({
    @ReturnItem(type = "double", name = "size", comment = "文件大小，单位MB")})
    public Object run(Map param) {
    	String patient_id = (String) param.get("patient_id");   	   		

		//正式库使用16
        Map<String, Object> connResult = (Map<String, Object>) connectionById.run(PatientUtil.dm_connection_id);
        Connection connection = (Connection) connResult.get("connection");
		String sql = "select * from cwaiads_patient_result";
        if (patient_id != null && !patient_id.trim().isEmpty()) {
            sql = "select * from cwaiads_patient_result where patient_id=?";
        }
        List<Map<String, Object>> result = createQueryResult(connection, sql, patient_id);

        return result;
    }

	private List<Map<String, Object>> createQueryResult(Connection connection, String sql, String patient_id){
        List<Map<String, Object>> result = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            if (patient_id != null && !patient_id.trim().isEmpty()) {
                statement.setString(1, patient_id);
            }

            try (ResultSet rs = statement.executeQuery()) {
                ResultSetMetaData metaData = rs.getMetaData();
                int columnCount = metaData.getColumnCount();

                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    for (int i = 1; i <= columnCount; i++) {
                        row.put(metaData.getColumnLabel(i), rs.getObject(i));
                    }
                    result.add(row);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询病人信息失败: " + e.getMessage(), e);
        }
        return result;
    }
}
