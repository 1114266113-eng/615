package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import com.sunsheen.hearken.Sunsheen_system.login.common.constant.R;
import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.dao.jform.entity.DataSourceType;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import io.micrometer.common.util.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.MapUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import javax.swing.plaf.IconUIResource;
import java.sql.*;
import java.util.*;

@Service("SelectTargetComponent")
@Slf4j
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class SelectTargetComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort connectionById;

    @Autowired
    @Qualifier("GetNeo4jLabelDataComponent")
    IDataPort getQueryData;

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
        String databaseType = MapUtils.getString(connectInfo, "database_type");
        if (StringUtils.isEmpty(databaseType)){
            throw new RuntimeException("的数据库类型为空，connectId:");
        }
        // 统一按小写比较：database_type 存的是字典文本，大小写与写法（kingbase8/kingbasees 等）可能不一
        String lowerType = databaseType.trim().toLowerCase();
        List<Map> rs = new ArrayList<>();
        Map map = new HashMap();
        map.put("username", connectInfo.get("db_username"));
        map.put("password", connectInfo.get("db_password"));
        List<Map<String, Object>> result = new ArrayList<>();
        if("neo4j".equals(lowerType)){
          return getNe04jData(connectId);
        }else if("elasticsearch".equals(lowerType)){
            map.put("ip", connectInfo.get("db_server_ip"));
            map.put("port", connectInfo.get("db_server_port"));
            map.put("url", connectInfo.get("url_config").toString()+connectInfo.get("db_server_ip")+":"+connectInfo.get("db_server_port"));
            return getElasticsearchIndices(connectId,map);
        }
        else if(lowerType.contains("postgres") || lowerType.contains("pgsql")
                || lowerType.contains("kingbase")) {
            // PostgreSQL / 人大金仓（金仓兼容 pg_catalog）：走 Connection 直查，Schema 需回退
            Map run1 =( Map) connectionById.run(connectInfo);
            Connection connection = (Connection)run1.get("connection");
            if (connection == null) {
                throw new RuntimeException("获取 PostgreSQL / 人大金仓 连接失败，connectId:" + connectId);
            }
            String dbSchema = MapUtils.getString(connectInfo, "db_public");
            if (StringUtils.isBlank(dbSchema)) {
                dbSchema = MapUtils.getString(connectInfo, "db_schema");
            }
            if (StringUtils.isBlank(dbSchema)) {
                dbSchema = "public";
            }
            rs= executeQuery(connection, dbSchema);
        }
        else {
            map.put("driver-class-name", connectInfo.get("database_driver"));
            map.put("dialect", getDialect(databaseType));
            // JDBC URL 需按数据库类型区分：
            //  MySQL 需要字符集/时区参数；Oracle 等不支持这些参数，若附加会被当作 service name 的一部分导致连接挂起(504)。
            String baseUrl = connectInfo.get("url_config").toString() + connectInfo.get("db_server_ip")
                    + ":" + connectInfo.get("db_server_port") + "/" + connectInfo.get("db_schema");
            if (lowerType.contains("mysql") || lowerType.contains("mariadb")) {
                map.put("url", baseUrl + "?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC");
            } else {
                map.put("url", baseUrl);
            }
            ServiceContexts.getDataSourceAdapter(DataSourceType.DATABASE).addDataSource(connectId, map);

            if (lowerType.contains("mysql") || lowerType.contains("mariadb")) {
                Map mysql = new HashMap<>();
                mysql.put("dbSchema", connectInfo.get("db_schema"));
                mysql.put("dataId", "selectTargetAll.mysql");
                mysql.put("persistenceUnit", connectId);
                rs = (List<Map>) queryData.run(mysql);
            } else if (lowerType.contains("oracle") || lowerType.contains("dm8")
                    || lowerType.contains("dameng")) {
                // Oracle / 达梦 共用一套口径：走 Druid 数据源 + DM(selectTargetAll.oracle / selectTargetAll.dm8)。
                // owner 取「登录用户名(大写)」——db_schema 存的是服务名(供拼接 JDBC URL 使用)，与 owner 语义不同。
                // 注意：这要求对应驱动在应用 classpath 中（pom 依赖或启动时加入 classpath），
                // 否则 Druid 会报 ClassNotFoundException。
                Object dbUser = connectInfo.get("db_username");
                String ownerSchema = (dbUser != null && !dbUser.toString().trim().isEmpty())
                        ? dbUser.toString().trim().toUpperCase()
                        : String.valueOf(connectInfo.get("db_schema"));
                Map ownerParam = new HashMap<>();
                ownerParam.put("dbSchema", ownerSchema);
                ownerParam.put("dataId", lowerType.contains("oracle")
                        ? "selectTargetAll.oracle" : "selectTargetAll.dm8");
                ownerParam.put("persistenceUnit", connectId);
                rs = (List<Map>) queryData.run(ownerParam);
            } else if (lowerType.contains("sqlserver") || lowerType.contains("mssql")) {
                Map sqlserver = new HashMap<>();
                sqlserver.put("dbSchema", connectInfo.get("db_schema"));
                sqlserver.put("dataId", "selectTargetAll.sqlserver");
                sqlserver.put("persistenceUnit", connectId);
                rs = (List<Map>) queryData.run(sqlserver);
            } else {
                // 不支持的类型明确报错，避免静默返回空表清单
                throw new RuntimeException("暂不支持的源库类型[" + databaseType
                        + "]，当前支持 MySQL/MariaDB、Oracle、达梦、PostgreSQL、人大金仓、SQL Server，connectId:" + connectId);
            }
        }
        for (Map rs1 : rs) {
                Map<String, Object> row = new HashMap<>();
                String tableName = str(rs1.get("table_name"));
                String comment = str(rs1.get("table_comment"));
                row.put("table_name", tableName);
                // 显示为「表名（注释）」；无注释(NULL/空串)或注释与表名相同(Neo4j/ES 场景)时只显示表名。
                row.put("table_comment",
                        (comment.isEmpty() || comment.equals(tableName))
                                ? tableName
                                : tableName + "（" + comment + "）");
                result.add(row);
            }
            return result;
    }

    /**
     * 空安全转字符串：null 转为空串，便于统一判断
     */
    private String str(Object o) {
        return o == null ? "" : o.toString();
    }

    /**
     * 查询Elasticsearch所有索引
     */
    private Object getElasticsearchIndices(String connectId, Map param) {
        // 添加Elasticsearch数据源
        ServiceContexts.getDataSourceAdapter(DataSourceType.ELASTICSEARCH).addDataSource(connectId, param);
        // 查询所有索引
        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("dataId", "selectEsData.esCatIndices");
        queryParam.put("persistenceUnit", connectId);
        queryParam.put("url",param.get("url")+"/_aliases");
        List<Map> rs = (List<Map>)queryData.run(queryParam);
        List<Map<String, Object>> result = new ArrayList<>();
        if (rs.size() > 0) {
            for (Map rs1 : rs) {
                Set<String> keys = rs1.keySet();
                for (String key : keys) {
                    if (!key.startsWith(".")) {
                        Map<String, Object> row = new HashMap<>();
                        row.put("table_name", key);
                        row.put("table_comment", key);
                        result.add(row);
                    }
                }
            }
        }
        return result;
    }


    private Object getNe04jData(String connectId) {
        List<Map<String, Object>> result = new ArrayList<>();
        Map param = new HashMap();
        param.put("connectId", connectId);
        List<Map> run =(List<Map>)getQueryData.run(param);
        for (Map map:run){
            Map<String, Object> row = new HashMap<>();
            row.put("table_name", map.get("label"));
            row.put("table_comment", map.get("label"));
            result.add(row);
        }
        return result;
    }

    public String getDialect(String databaseType) {
        if (databaseType == null) return "MySQLDialect";
        String type = databaseType.toLowerCase();
        switch (type) {
            case "mysql":
            case "mariadb":
                return "MySQLDialect";
            case "oracle":
                return "OracleDialect";
            case "postgresql":
            case "postgres":
                return "PostgreSQLDialect";
            case "sqlserver":
            case "mssql":
                return "SQLServerDialect";
            case "kingbase":
            case "kingbase8":
            case "kingbasees":
                return "PostgreSQLDialect";
            case "dm8":
            case "dameng":
                return "OracleDialect";
            case "h2":
                return "H2Dialect";
            case "db2":
                return "DB2Dialect";
            default:
                return "MySQLDialect";
        }
    }

    /**
     * 使用 Connection 执行 PostgreSQL 查询
     */
    public List<Map> executeQuery(Connection connection, String dbSchema) {
        List<Map> resultList = new ArrayList<>();

        // SQL 语句（使用参数化）
        // 不再过滤注释为空的表：无注释的表同样需要能被选择显示（COALESCE 保证此时返回空串）
        String sql = "SELECT tablename AS table_name, " +
                "COALESCE(obj_description(c.oid), '') AS table_comment " +
                "FROM pg_catalog.pg_tables t " +
                "JOIN pg_class c ON t.tablename = c.relname " +
                "WHERE t.schemaname = '" + dbSchema + "' " +
                "AND c.relkind = 'r'";

        Statement stmt = null;
        ResultSet rs = null;

        try {
            // 创建 Statement
            stmt = connection.createStatement();

            // 执行查询
            rs = stmt.executeQuery(sql);

            // 获取结果集元数据
            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            // 遍历结果集
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    String columnName = metaData.getColumnName(i);
                    Object value = rs.getObject(i);
                    row.put(columnName, value);
                }
                resultList.add(row);
            }

            log.info("查询成功，返回 {} 条记录", resultList.size());

        } catch (Exception e) {
            log.error("执行查询失败", e);
        } finally {
            // 关闭资源
            try {
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
            } catch (Exception e) {
                log.warn("关闭资源失败", e);
            }
        }

        return resultList;
    }
}
