package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import io.micrometer.common.util.StringUtils;
import org.apache.commons.collections.MapUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service("SelectTargetComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class SelectTargetComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort connectionById;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "SelectTargetComponent", memo = "源数据表获取", type = "data")
    @Params({@ParamItem(type = "java.lang.String", name = "connectId", comment = "连接id")})
    @Returns({@ReturnItem(type = "java.util.List", name = "tables", comment = "返回表列表")})
    public Object run(Map param) {
        String connectId = MapUtils.getString(param, "connectId");
        if (StringUtils.isBlank(connectId)) {
            throw new RuntimeException("连接id不能为空");
        }

        param.put("dataId", "StructuredGather.selectConfigById");
        List<Map> run = (List<Map>) queryData.run(param);
        if (CollectionUtils.isEmpty(run)) {
            throw new RuntimeException("未找到对应的连接配置，connectId:" + connectId);
        }

        Map<String, Object> connectInfo = run.get(0);

//        printDebugInfo(connectInfo);

        String databaseType = MapUtils.getString(connectInfo, "database_type");

        List<Map<String, Object>> result = new ArrayList<>();

        Map sourceConnInfo = (Map) connectionById.run(connectId);
        Connection sourceConn = (Connection) sourceConnInfo.get("connection");

        try {
            String sql = getQuerySql(databaseType, connectInfo);
            System.out.println("执行SQL: " + sql);
            try (Statement stmt = sourceConn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("table_name", rs.getString("table_name"));
                    row.put("table_comment", rs.getString("table_comment"));
                    result.add(row);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询表信息失败: " + e.getMessage(), e);
        }

        return result;
    }

    /**
     * 打印调试信息
     */
    public void printDebugInfo(Map<String, Object> connectInfo) {
        System.out.println("=== 数据库连接信息 ===");
        System.out.println("database_type: " + MapUtils.getString(connectInfo, "database_type"));
        System.out.println("db_server_ip: " + MapUtils.getString(connectInfo, "db_server_ip"));
        System.out.println("db_server_port: " + MapUtils.getString(connectInfo, "db_server_port"));
        System.out.println("db_schema: " + MapUtils.getString(connectInfo, "db_schema"));
        System.out.println("db_username: " + MapUtils.getString(connectInfo, "db_username"));
        System.out.println("url_config: " + MapUtils.getString(connectInfo, "url_config"));
        System.out.println("====================");
    }

    /**
     * 根据数据库类型获取查询表信息的SQL（全部使用 db_schema）
     */
    private String getQuerySql(String databaseType, Map<String, Object> connectInfo) {
        String dbSchema = MapUtils.getString(connectInfo, "db_schema");

        if (StringUtils.isBlank(dbSchema)) {
            throw new RuntimeException("数据库实例(db_schema)不能为空");
        }

        switch (databaseType.toLowerCase()) {
            case "mysql":
            case "mariadb":
                return "SELECT table_name, table_comment " +
                        "FROM information_schema.tables " +
                        "WHERE table_schema = '" + dbSchema + "' " +
                        "AND table_type = 'BASE TABLE' " +
                        "AND (table_comment IS NOT NULL AND table_comment != '')";

            case "oracle":
                String owner = dbSchema.toUpperCase();
                return "SELECT table_name, comments AS table_comment " +
                        "FROM all_tab_comments " +
                        "WHERE owner = '" + owner + "' " +
                        "AND table_type = 'TABLE' " +
                        "AND comments IS NOT NULL";

            case "postgresql":
                return "SELECT tablename AS table_name, " +
                        "COALESCE(obj_description(c.oid), '') AS table_comment " +
                        "FROM pg_catalog.pg_tables t " +
                        "JOIN pg_class c ON t.tablename = c.relname " +
                        "WHERE t.schemaname = '" + dbSchema + "' " +
                        "AND c.relkind = 'r' " +
                        "AND obj_description(c.oid) IS NOT NULL " +
                        "AND obj_description(c.oid) != ''";

            case "sqlserver":
                return "SELECT t.name AS table_name, " +
                        "CAST(ep.value AS VARCHAR(500)) AS table_comment " +
                        "FROM " + dbSchema + ".sys.tables t " +
                        "LEFT JOIN " + dbSchema + ".sys.extended_properties ep " +
                        "ON ep.major_id = t.object_id " +
                        "AND ep.minor_id = 0 " +
                        "AND ep.name = 'MS_Description' " +
                        "WHERE ep.value IS NOT NULL AND ep.value != ''";

            case "dm":
                return "SELECT table_name, comments AS table_comment " +
                        "FROM all_tab_comments " +
                        "WHERE owner = '" + dbSchema.toUpperCase() + "' " +
                        "AND table_type = 'TABLE' " +
                        "AND comments IS NOT NULL";

            default:
                return "SELECT table_name, table_comment " +
                        "FROM information_schema.tables " +
                        "WHERE table_schema = '" + dbSchema + "' " +
                        "AND table_type = 'BASE TABLE'";
        }
    }
}
