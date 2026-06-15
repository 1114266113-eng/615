package com.sunsheen.hearken.Sunsheen_system.component;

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

        printDebugInfo(connectInfo);

        String databaseType = MapUtils.getString(connectInfo, "database_type");
        String driverClass = getDriverClass(databaseType, connectInfo);
        if (StringUtils.isNotBlank(driverClass)) {
            try {
                Class.forName(driverClass);
            } catch (ClassNotFoundException e) {
                throw new RuntimeException("加载数据库驱动失败: " + driverClass + ", 数据库类型: " + databaseType, e);
            }
        }

        String jdbcUrl = buildJdbcUrl(connectInfo);
        String username = MapUtils.getString(connectInfo, "db_username");
        String password = MapUtils.getString(connectInfo, "db_password");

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
     * 获取驱动类名
     */
    public String getDriverClass(String databaseType, Map<String, Object> connectInfo) {
        // 优先使用配置中的驱动
        String dbDriver = MapUtils.getString(connectInfo, "database_driver");
        if (StringUtils.isNotBlank(dbDriver)) {
            return dbDriver;
        }

        // 根据数据库类型返回默认驱动
        switch (databaseType.toLowerCase()) {
            case "mysql":
                return "com.mysql.cj.jdbc.Driver";
            case "mariadb":
                return "org.mariadb.jdbc.Driver";
            case "oracle":
                return "oracle.jdbc.OracleDriver";
            case "postgresql":
                return "org.postgresql.Driver";
            case "sqlserver":
                return "com.microsoft.sqlserver.jdbc.SQLServerDriver";
            case "dm":
                return "dm.jdbc.driver.DmDriver";
            default:
                return null;
        }
    }

    /**
     * 构建JDBC URL（全部使用 db_schema）
     */
    private String buildJdbcUrl(Map<String, Object> connectInfo) {
        String databaseType = MapUtils.getString(connectInfo, "database_type");
        String ip = MapUtils.getString(connectInfo, "db_server_ip");
        String port = MapUtils.getString(connectInfo, "db_server_port");
        String dbSchema = MapUtils.getString(connectInfo, "db_schema");
        String urlConfig = MapUtils.getString(connectInfo, "url_config");
        String encoded = MapUtils.getString(connectInfo, "db_encoded");

        // 校验 db_schema 不能为空
        if (StringUtils.isBlank(dbSchema)) {
            throw new RuntimeException("数据库实例(db_schema)不能为空");
        }

        // 确定URL前缀
        String prefix;
        if (StringUtils.isNotBlank(urlConfig)) {
            prefix = urlConfig;
        } else {
            prefix = getDefaultPrefix(databaseType);
        }

        // 确保前缀格式正确
        if (!prefix.endsWith("://") && !prefix.endsWith(":") && !prefix.endsWith("@")) {
            prefix = prefix + "://";
        }

        // 构建基础地址
        String address = prefix + ip + ":" + port;

        String jdbcUrl;
        // 根据数据库类型构建完整URL（全部使用 db_schema）
        switch (databaseType.toLowerCase()) {
            case "mysql":
            case "mariadb":
                // MySQL: jdbc:mysql://ip:port/db_schema?参数
                jdbcUrl = address + "/" + dbSchema + getMysqlParams(encoded);
                break;

            case "oracle":
                // Oracle: jdbc:oracle:thin:@ip:port:db_schema (SID)
                jdbcUrl = address + ":" + dbSchema;
                break;

            case "postgresql":
                // PostgreSQL: jdbc:postgresql://ip:port/db_schema
                jdbcUrl = address + "/" + dbSchema;
                break;

            case "sqlserver":
                // SQL Server: jdbc:sqlserver://ip:port;databaseName=db_schema
                jdbcUrl = address + ";databaseName=" + dbSchema;
                break;

            case "dm":
                // 达梦数据库: jdbc:dm://ip:port/db_schema
                jdbcUrl = address + "/" + dbSchema;
                break;

            default:
                // 其他数据库使用通用格式
                jdbcUrl = address + "/" + dbSchema;
                break;
        }

        System.out.println("构建的JDBC URL: " + jdbcUrl);
        return jdbcUrl;
    }

    /**
     * 获取默认的URL前缀
     */
    public String getDefaultPrefix(String databaseType) {
        switch (databaseType.toLowerCase()) {
            case "mysql":
                return "jdbc:mysql://";
            case "mariadb":
                return "jdbc:mariadb://";
            case "oracle":
                return "jdbc:oracle:thin:@";
            case "postgresql":
                return "jdbc:postgresql://";
            case "sqlserver":
                return "jdbc:sqlserver://";
            case "dm":
                return "jdbc:dm://";
            default:
                return "jdbc:" + databaseType.toLowerCase() + "://";
        }
    }

    /**
     * 获取MySQL连接参数
     */
    public String getMysqlParams(String encoded) {
        String charset = StringUtils.isNotBlank(encoded) ? encoded : "utf8";
        return "?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=" + charset + "&allowPublicKeyRetrieval=true";
    }

    /**
     * 根据数据库类型获取查询表信息的SQL（全部使用 db_schema）
     */
    private String getQuerySql(String databaseType, Map<String, Object> connectInfo) {
        String dbSchema = MapUtils.getString(connectInfo, "db_schema");

        // 校验 db_schema 不能为空
        if (StringUtils.isBlank(dbSchema)) {
            throw new RuntimeException("数据库实例(db_schema)不能为空");
        }

        switch (databaseType.toLowerCase()) {
            case "mysql":
            case "mariadb":
                // MySQL 使用 db_schema 作为数据库名
                return "SELECT table_name, table_comment " +
                        "FROM information_schema.tables " +
                        "WHERE table_schema = '" + dbSchema + "' " +
                        "AND table_type = 'BASE TABLE' " +
                        "AND (table_comment IS NOT NULL AND table_comment != '')";

            case "oracle":
                // Oracle 使用 db_schema 作为 owner
                String owner = dbSchema.toUpperCase();
                return "SELECT table_name, comments AS table_comment " +
                        "FROM all_tab_comments " +
                        "WHERE owner = '" + owner + "' " +
                        "AND table_type = 'TABLE' " +
                        "AND comments IS NOT NULL";

            case "postgresql":
                // PostgreSQL 使用 db_schema 作为 schemaname
                return "SELECT tablename AS table_name, " +
                        "COALESCE(obj_description(c.oid), '') AS table_comment " +
                        "FROM pg_catalog.pg_tables t " +
                        "JOIN pg_class c ON t.tablename = c.relname " +
                        "WHERE t.schemaname = '" + dbSchema + "' " +
                        "AND c.relkind = 'r' " +
                        "AND obj_description(c.oid) IS NOT NULL " +
                        "AND obj_description(c.oid) != ''";

            case "sqlserver":
                // SQL Server 使用 db_schema 作为数据库名
                return "SELECT t.name AS table_name, " +
                        "CAST(ep.value AS VARCHAR(500)) AS table_comment " +
                        "FROM " + dbSchema + ".sys.tables t " +
                        "LEFT JOIN " + dbSchema + ".sys.extended_properties ep " +
                        "ON ep.major_id = t.object_id " +
                        "AND ep.minor_id = 0 " +
                        "AND ep.name = 'MS_Description' " +
                        "WHERE ep.value IS NOT NULL AND ep.value != ''";

            case "dm":
                // 达梦数据库使用 db_schema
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