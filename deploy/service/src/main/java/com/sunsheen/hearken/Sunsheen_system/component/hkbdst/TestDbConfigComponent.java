package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.*;

@Service("TestDbConfigComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class TestDbConfigComponent extends ABaseComponent {

    @Override
    @MultiTransactional
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "TestDbConfigComponent", memo = "数据库连接测试", type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据源配置列表")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> testResults = new ArrayList<>();

        // 从param中获取数据源配置列表
        List<Map<String, Object>> dataSourceList = getDataSourceListFromParam(param);

        if (dataSourceList == null || dataSourceList.isEmpty()) {
            result.put("code", -1);
            result.put("message", "未提供数据源配置信息，请传入data参数");
            result.put("timestamp", new Date());
            return result;
        }

        int successCount = 0;
        int failCount = 0;

        for (Map<String, Object> dsMap : dataSourceList) {
            DataSourceConfig ds = parseDataSourceConfig(dsMap);
            Map<String, Object> testResult = testConnection(ds);
            testResults.add(testResult);

            if ((Boolean) testResult.get("success")) {
                successCount++;
            } else {
                failCount++;
            }
        }

        result.put("code", 0);
        result.put("message", "测试完成");
        result.put("total", dataSourceList.size());
        result.put("success", successCount);
        result.put("fail", failCount);
        result.put("results", testResults);
        result.put("timestamp", new Date());

        return result;
    }

    /**
     * 从param中获取数据源列表
     * 支持两种格式：
     * 1. param中包含 "data" 键，值为List
     * 2. param本身包含数据源列表
     */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getDataSourceListFromParam(Map param) {
        List<Map<String, Object>> dataSourceList = null;

        // 尝试从 "data" 键获取
        if (param.containsKey("data")) {
            Object dataObj = param.get("data");
            if (dataObj instanceof List) {
                dataSourceList = (List<Map<String, Object>>) dataObj;
            } else if (dataObj instanceof Map) {
                // 如果data是单个对象，转换为列表
                dataSourceList = new ArrayList<>();
                dataSourceList.add((Map<String, Object>) dataObj);
            }
        }
        // 如果没有 "data" 键，尝试从 "dataSourceList" 获取
        else if (param.containsKey("dataSourceList")) {
            Object listObj = param.get("dataSourceList");
            if (listObj instanceof List) {
                dataSourceList = (List<Map<String, Object>>) listObj;
            }
        }
        // 如果param本身就是List
        else if (param.get("list") != null) {
            Object listObj = param.get("list");
            if (listObj instanceof List) {
                dataSourceList = (List<Map<String, Object>>) listObj;
            }
        }

        return dataSourceList;
    }

    /**
     * 解析数据源配置
     */
    private DataSourceConfig parseDataSourceConfig(Map<String, Object> dsMap) {
        DataSourceConfig ds = new DataSourceConfig();

        ds.id = getStringValue(dsMap, "id");
        ds.name = getStringValue(dsMap, "name");
        ds.source = getStringValue(dsMap, "source");
        ds.type = getStringValue(dsMap, "type");
        ds.host = getStringValue(dsMap, "host");
        ds.port = getStringValue(dsMap, "port");
        ds.username = getStringValue(dsMap, "username");
        ds.password = getStringValue(dsMap, "password");
        ds.driverClassName = getStringValue(dsMap, "driverClassName");
        ds.urlPrefix = getStringValue(dsMap, "urlPrefix");
        ds.database = getStringValue(dsMap, "database");

        // 如果name为空，自动生成
        if (ds.name == null || ds.name.isEmpty()) {
            ds.name = ds.type + "-" + (ds.database != null ? ds.database : ds.id);
        }

        // 如果driverClassName为空，根据类型自动推断
        if (ds.driverClassName == null || ds.driverClassName.isEmpty()) {
            ds.driverClassName = getDefaultDriverByType(ds.type);
        }

        // 如果urlPrefix为空，根据类型自动推断
        if (ds.urlPrefix == null || ds.urlPrefix.isEmpty()) {
            ds.urlPrefix = getDefaultUrlPrefixByType(ds.type);
        }

        return ds;
    }

    /**
     * 根据数据库类型获取默认驱动
     */
    private String getDefaultDriverByType(String type) {
        if (type == null) return null;
        switch (type.toLowerCase()) {
            case "mysql":
                return "com.mysql.cj.jdbc.Driver";
            case "postgresql":
                return "org.postgresql.Driver";
            case "oracle":
                return "oracle.jdbc.OracleDriver";
            case "kingbase8":
            case "kbdb":
                return "com.kingbase8.Driver";
            case "sqlserver":
                return "com.microsoft.sqlserver.jdbc.SQLServerDriver";
            default:
                return null;
        }
    }

    /**
     * 根据数据库类型获取默认URL前缀
     */
    private String getDefaultUrlPrefixByType(String type) {
        if (type == null) return null;
        switch (type.toLowerCase()) {
            case "mysql":
                return "jdbc:mysql://";
            case "postgresql":
                return "jdbc:postgresql://";
            case "oracle":
                return "jdbc:oracle:thin:@//";
            case "kingbase8":
            case "kbdb":
                return "jdbc:kingbase8://";
            case "sqlserver":
                return "jdbc:sqlserver://";
            default:
                return null;
        }
    }

    /**
     * 安全获取字符串值
     */
    private String getStringValue(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) return null;
        // 如果是数字类型，转为字符串
        if (value instanceof Number) {
            return String.valueOf(value);
        }
        return value.toString();
    }

    /**
     * 测试单个数据源连接
     */
    private Map<String, Object> testConnection(DataSourceConfig ds) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", ds.id);
        result.put("name", ds.name);
        result.put("type", ds.type);
        result.put("host", ds.host);
        result.put("port", ds.port);
        result.put("database", ds.database);
        result.put("username", ds.username);

        // 检查必要参数
        if (ds.host == null || ds.host.isEmpty()) {
            result.put("success", false);
            result.put("message", "缺少必要参数: host");
            return result;
        }
        if (ds.port == null || ds.port.isEmpty()) {
            result.put("success", false);
            result.put("message", "缺少必要参数: port");
            return result;
        }
        if (ds.driverClassName == null || ds.driverClassName.isEmpty()) {
            result.put("success", false);
            result.put("message", "无法确定驱动类名，请指定 driverClassName");
            return result;
        }

        String jdbcUrl = buildJdbcUrl(ds);
        result.put("jdbcUrl", jdbcUrl);

        Connection conn = null;
        long startTime = System.currentTimeMillis();

        try {
            // 加载驱动
            Class.forName(ds.driverClassName);

            // 尝试连接
            conn = DriverManager.getConnection(jdbcUrl, ds.username, ds.password);

            // 测试连接有效性
            boolean isValid = conn.isValid(5);
            long endTime = System.currentTimeMillis();

            result.put("success", true);
            result.put("message", "连接成功");
            result.put("isValid", isValid);
            result.put("connectionClass", conn.getClass().getName());
            result.put("responseTime", endTime - startTime + "ms");

        } catch (ClassNotFoundException e) {
            result.put("success", false);
            result.put("message", "驱动类未找到: " + ds.driverClassName);
            result.put("error", e.getMessage());
            result.put("responseTime", System.currentTimeMillis() - startTime + "ms");
        } catch (SQLException e) {
            result.put("success", false);
            result.put("message", "连接失败: " + e.getMessage());
            result.put("error", e.getMessage());
            result.put("sqlState", e.getSQLState());
            result.put("errorCode", e.getErrorCode());
            result.put("responseTime", System.currentTimeMillis() - startTime + "ms");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "未知错误: " + e.getMessage());
            result.put("error", e.getMessage());
            result.put("responseTime", System.currentTimeMillis() - startTime + "ms");
        } finally {
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException e) {
                    // 忽略关闭异常
                }
            }
        }

        return result;
    }

    /**
     * 构建JDBC URL
     */
    private String buildJdbcUrl(DataSourceConfig ds) {
        if (ds.urlPrefix == null || ds.urlPrefix.isEmpty()) {
            return "无法构建URL: urlPrefix为空";
        }

        StringBuilder url = new StringBuilder(ds.urlPrefix);
        url.append(ds.host);
        url.append(":");
        url.append(ds.port);

        String type = ds.type != null ? ds.type.toLowerCase() : "";

        // 根据不同数据库类型添加路径
        if ("oracle".equals(type)) {
            if (ds.database != null && !ds.database.isEmpty()) {
                url.append("/");
                url.append(ds.database);
            }
        } else if ("postgresql".equals(type)) {
            if (ds.database != null && !ds.database.isEmpty()) {
                url.append("/");
                url.append(ds.database);
            }
        } else if ("mysql".equals(type)) {
            if (ds.database != null && !ds.database.isEmpty()) {
                url.append("/");
                url.append(ds.database);
                url.append("?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true");
            }
        } else if ("kingbase8".equals(type) || "kbdb".equals(type)) {
            if (ds.database != null && !ds.database.isEmpty()) {
                url.append("/");
                url.append(ds.database);
            }
        } else if ("sqlserver".equals(type)) {
            if (ds.database != null && !ds.database.isEmpty()) {
                url.append(";databaseName=");
                url.append(ds.database);
            }
        } else {
            // 默认添加数据库名
            if (ds.database != null && !ds.database.isEmpty()) {
                url.append("/");
                url.append(ds.database);
            }
        }

        return url.toString();
    }

    /**
     * 数据源配置内部类
     */
    private static class DataSourceConfig {
        String id;
        String source;
        String type;
        String username;
        String host;
        String port;
        String password;
        String driverClassName;
        String urlPrefix;
        String database;
        String name;
    }
}