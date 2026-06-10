package com.sunsheen.hearken.Sunsheen_system.login.common;

import org.apache.commons.collections.MapUtils;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class DatabaseHelper {
    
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
        String dbDriver = MapUtils.getString(connectInfo, "database_driver");
        if (org.springframework.util.StringUtils.hasText(dbDriver)) {
            return dbDriver;
        }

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
        String charset = org.springframework.util.StringUtils.hasText(encoded) ? encoded : "utf8";
        return "?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=" + charset + "&allowPublicKeyRetrieval=true";
    }
}