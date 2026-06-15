package com.sunsheen.hearken.bdst.external.api;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 获取病人信息构件
 */
@Service("com.sunsheen.hearken.bdst.external.api.PatientDataComponent")
@BixComponentPackage(dirname = "hkbdst/gather", type = "SYSTEM")
public class PatientDataComponent extends ABaseComponent {

    
    // @Autowired
    // @Qualifier("GetDatabaseConnectionByIdComponent")
    // IDataPort connectionById;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote
    @Component(name = "PatientDataComponent", memo = "获取病人信息", type = "data")
    @Params({
        @ParamItem(type = "String", name = "patient_id", comment = "病人记录ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集数据")
    })
    public Object run(Map param) {
        String patient_id = (String) param.get("patient_id");
        // //正式库使用14
        // Map<String, Object> connResult = (Map<String, Object>) connectionById.run(PatientUtil.ods_connection_id);
        // Connection connection = (Connection) connResult.get("connection");

        // if (connection == null) {
        //     throw new RuntimeException("数据库连接为空");
        // }

        // String sql = "select * from data_patient_information_test order by patient_create_time desc";
        // if (patient_id != null && !patient_id.trim().isEmpty()) {
        //     sql = "select a.patient_name,c.* from data_patient_information_test a,cwaiads_register_test b,cwaiads_doctor_information_test c" + 
        //                         " where a.patient_id=? and a.patient_id=b.patient_id and b.doctor_id=c.doctor_id";
        // }
        // List<Map<String, Object>> result = PatientUtil.createQueryResult(connection, sql, patient_id);
        Map pa = new HashMap<>();
        if (patient_id != null && !patient_id.trim().isEmpty()) {
            pa.put("patient_id", patient_id);
            pa.put("dataId", "PatientData.getPatientDetail");
        }else{
            pa.put("dataId", "PatientData.getPatientList");
        }
       
        return queryDataForList.run(pa);
    }
}
