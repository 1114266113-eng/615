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

public class PatientUtil {
    /**
     * dm数据库连接ID，正式库使用16
     */
    public static String dm_connection_id = "16";
    /**
     * ods数据库连接ID，正式库使用14
     */
    public static String ods_connection_id = "14";


    public static List<Map<String, Object>> createQueryResult(Connection connection, String sql, String patient_id){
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