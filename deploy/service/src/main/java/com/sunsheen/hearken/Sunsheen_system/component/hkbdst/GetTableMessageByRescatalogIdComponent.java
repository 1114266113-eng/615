package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import cn.hutool.core.util.ObjectUtil;
import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.dao.jform.entity.DataSourceType;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.sql.*;
import java.util.*;

@Service("GetTableMessageByRescatalogIdComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class GetTableMessageByRescatalogIdComponent extends ABaseComponent {

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort connectionById;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    @Autowired
    @Qualifier("AddDatabaseConfigByIdComponent")
    IDataPort addConfigById;

    @Override
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "GetTableMessageByRescatalogIdComponent", memo = "根据RescatalogId获取表数据（支持条件查询）",type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        // 获取分页参数，默认第1页，每页10条
        int pageNum = param.get("pageNum") != null ? Integer.parseInt(param.get("pageNum").toString()) : 1;
        int pageSize = param.get("pageSize") != null ? Integer.parseInt(param.get("pageSize").toString()) : 10;
        int offset = (pageNum - 1) * pageSize;

        // 获取rescatalog_id
        String rescatalogId = param.get("rescatalog_id") != null ? param.get("rescatalog_id").toString() : null;
        if (rescatalogId == null || rescatalogId.isEmpty()) {
            Map<String, Object> errorResult = new HashMap<>();
            errorResult.put("success", false);
            errorResult.put("message", "rescatalog_id参数不能为空");
            return errorResult;
        }

        // 提取查询条件（排除分页参数和rescatalog_id）
        Map<String, Object> queryConditions = new HashMap<>();
        for (Object key : param.keySet()) {
            String keyStr = key.toString();
            // 排除分页参数和rescatalog_id
            if (!"pageNum".equals(keyStr) && !"pageSize".equals(keyStr) && !"rescatalog_id".equals(keyStr)) {
                Object value = param.get(keyStr);
                if (value != null && !value.toString().isEmpty()) {
                    queryConditions.put(keyStr, value);
                }
            }
        }

        param.put("dataId","Rescatalog.selectRescatalog");
        List<Map> run = (List<Map>) queryData.run(param);

        if (run.size() > 0) {
             String targetConnectId = (String)run.get(0).get("target_connect_id");
            String tableName = (String) run.get(0).get("table_code");
            param.put("dataId", "StructuredGather.selectConfigById");
            param.put("connectId",targetConnectId);
            List<Map> run1 = (List<Map>) queryData.run(param);
            if (CollectionUtils.isEmpty(run)) {
                throw new RuntimeException("未找到对应的连接配置，connectId:" + targetConnectId);
            }
            Map<String, Object> connectInfo = run1.get(0);

            Map paramMap=new HashMap();
            paramMap.put("url",connectInfo.get("db_server_ip").toString()+connectInfo.get("db_server_port"));
            paramMap.put("driver-class-name",connectInfo.get("database_driver"));
            paramMap.put("username",connectInfo.get("db_username"));
            paramMap.put("password",connectInfo.get("db_password"));
            addConfigById.run(targetConnectId);
            try {
                // 获取表信息（包括字段信息和数据），支持条件查询
                Map<String, Object> result = getTableInfoWithConditions(connectInfo,rescatalogId,targetConnectId, tableName, queryConditions, offset, pageSize);
                Map amplifyResult = new HashMap();
                    result.put("result",amplifyResult);
                    result.put("type","database");
                    return result;
            } catch (SQLException e) {
                e.printStackTrace();
                Map<String, Object> errorResult = new HashMap<>();
                errorResult.put("success", false);
                errorResult.put("message", "获取表信息失败: " + e.getMessage());
                return errorResult;
            }
        }

        Map<String, Object> errorResult = new HashMap<>();
        errorResult.put("success", false);
        errorResult.put("message", "未找到表信息");
        return errorResult;
    }

    /**
     * 获取表的字段信息和数据（支持条件查询和分页）
     */
    private Map<String, Object> getTableInfoWithConditions( Map<String, Object> connectInfo,String rescatalogId,String targetConnectId, String tableName,
                                                           Map<String, Object> conditions,
                                                           int offset, int pageSize) throws SQLException {
        Map<String, Object> result = new HashMap<>();

        // 1. 获取表字段信息
        List<Map<String, Object>> columns = getTableColumns(rescatalogId);
        result.put("columns", columns);

        // 2. 构建查询条件
        String whereClause = buildWhereClause(conditions, columns,
                connectInfo.get("database_type") == null ? "" : connectInfo.get("database_type").toString());

        // 3. 获取表总记录数（带条件）
        int totalCount = getTableTotalCountWithCondition(targetConnectId, tableName, whereClause);
        result.put("totalCount", totalCount);

        // 4. 获取分页数据（带条件）
        List<Map<String, Object>> data = getTableDataWithCondition(connectInfo,targetConnectId, tableName, whereClause, offset, pageSize);
        result.put("data", data);
        result.put("pageNum", offset / pageSize + 1);
        result.put("pageSize", pageSize);
        result.put("totalPages", (int) Math.ceil((double) totalCount / pageSize));
        result.put("success", true);
        result.put("conditions", conditions); // 返回使用的查询条件

        return result;
    }

    /**
     * 构建WHERE子句
     */
    private String buildWhereClause(Map<String, Object> conditions, List<Map<String, Object>> columns,
                                    String databaseType) {
        if (conditions == null || conditions.isEmpty()) {
            return "";
        }

        StringBuilder whereClause = new StringBuilder();
        List<String> validConditions = new ArrayList<>();

        // 获取字段名列表（用于验证条件字段是否存在）
        Set<String> columnNames = new HashSet<>();
        for (Map<String, Object> col : columns) {
            columnNames.add(col.get("columnName").toString().toLowerCase());
        }

        for (Map.Entry<String, Object> entry : conditions.entrySet()) {
            String fieldName = entry.getKey();
            Object value = entry.getValue();

            // 验证字段是否存在（忽略大小写）
            if (columnNames.contains(fieldName.toLowerCase())) {
                // 处理不同类型的值
                String condition = buildCondition(fieldName, value, databaseType);
                if (condition != null) {
                    validConditions.add(condition);
                }
            }
        }

        if (!validConditions.isEmpty()) {
            whereClause.append(" WHERE ");
            whereClause.append(String.join(" AND ", validConditions));
        }

        return whereClause.toString();
    }

    /**
     * 构建单个条件（列名按数据库类型加引号，避免达梦等库未加引号转大写后找不到小写物理列）
     */
    private String buildCondition(String fieldName, Object value, String databaseType) {
        if (value == null) {
            return null;
        }

        String valueStr = value.toString().trim();
        if (valueStr.isEmpty()) {
            return null;
        }

        String column = quoteIdentifier(fieldName, databaseType);

        // 判断是否为数字
        boolean isNumeric = isNumeric(valueStr);

        // 判断是否为日期时间
        boolean isDateTime = isDateTime(valueStr);

        if (isNumeric) {
            // 数字类型精确匹配
            return column + " = " + valueStr;
        } else if (isDateTime) {
            // 日期时间类型精确匹配
            return column + " = '" + valueStr + "'";
        } else {
            // 字符串类型使用LIKE模糊查询（包含匹配）
            return column + " LIKE '%" + escapeSql(valueStr) + "%'";
        }
    }

    private String quoteIdentifier(String name, String databaseType) {
        String type = databaseType == null ? "" : databaseType.toLowerCase();
        if (type.contains("mysql")) {
            return "`" + name + "`";
        }
        return "\"" + name + "\"";
    }

    /**
     * 判断是否为数字
     */
    private boolean isNumeric(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        try {
            Double.parseDouble(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * 判断是否为日期时间
     */
    private boolean isDateTime(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        // 简单判断是否包含日期时间格式
        return str.matches("^\\d{4}-\\d{2}-\\d{2}(\\s+\\d{2}:\\d{2}:\\d{2})?$") ||
                str.matches("^\\d{4}/\\d{2}/\\d{2}(\\s+\\d{2}:\\d{2}:\\d{2})?$");
    }

    /**
     * SQL转义，防止SQL注入
     */
    private String escapeSql(String str) {
        if (str == null) {
            return null;
        }
        return str.replace("'", "''")
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    /**
     * 获取表的总记录数（带条件）
     */
    private int getTableTotalCountWithCondition(String targetConnectId, String tableName, String whereClause)  {
        Map countMap=new HashMap();
        countMap.put("dataId","selectTableColumns.count");
        countMap.put("persistenceUnit",targetConnectId);
        countMap.put("tableName",tableName);
        countMap.put("whereClause",whereClause);
         List<Map> run = (List<Map>)queryData.run(countMap);
         if (run.size()>0){
             Object result = run.get(0).get("COUNT(*)");
             return  ((Number) result).intValue();
         }
         return 0;
    }

    /**
     * 获取表的分页数据（带条件）
     */
    private List<Map<String, Object>> getTableDataWithCondition(Map<String, Object> connectInfo,String targetConnectId, String tableName,
                                                                String whereClause, int offset, int pageSize)  {
        List<Map<String, Object>> data = new ArrayList<>();

        // 构建分页SQL（带条件）
        String sql = buildPaginationSqlWithCondition(connectInfo, tableName, whereClause, offset, pageSize);
        Map run =new HashMap();
        run.put("dataId","selectTableColumns.sql");
        run.put("persistenceUnit",targetConnectId);
        run.put("sql",sql);
         return  (List<Map<String, Object>>)queryData.run(run);
    }

    /**
     * 根据数据库类型构建分页SQL（带条件）
     */
    private String buildPaginationSqlWithCondition(Map<String, Object> connectInfo, String tableName,
                                                   String whereClause, int offset, int pageSize)  {
        String dbType = (String)connectInfo.get("data_type");

        String baseSql = "SELECT * FROM " + tableName + whereClause;

        if ("mysql".equalsIgnoreCase(dbType) || "mariadb".equalsIgnoreCase(dbType)) {
            return baseSql + " LIMIT " + offset + ", " + pageSize;
        } else if ("oracle".equalsIgnoreCase(dbType)) {
            int endRow = offset + pageSize;
            return "SELECT * FROM (SELECT a.*, ROWNUM rnum FROM (" + baseSql + ") a WHERE ROWNUM <= " + endRow + ") WHERE rnum > " + offset;
        } else if ("postgresql".equalsIgnoreCase(dbType)) {
            return baseSql + " LIMIT " + pageSize + " OFFSET " + offset;
        } else if ("sqlserver".equalsIgnoreCase(dbType)) {
            return baseSql + " ORDER BY (SELECT NULL) OFFSET " + offset + " ROWS FETCH NEXT " + pageSize + " ROWS ONLY";
        } else {
            // 默认使用LIMIT
            return baseSql + " LIMIT " + offset + ", " + pageSize;
        }
    }

    /**
     * 获取表的字段信息
     */
    private List<Map<String, Object>> getTableColumns(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", "MetaDataType.selectMetaDataByRescatalogId");
        param.put("rescatalog_id", rescatalogId);
        List<Map<String, Object>> metaList = (List<Map<String, Object>>) queryData.run(param);

        List<Map<String, Object>> columns = new ArrayList<>();
        for (Map<String, Object> meta : metaList) {
            Map<String, Object> col = new HashMap<>();
            col.put("columnName", meta.getOrDefault("metadata_code", ""));
            col.put("dataType", meta.getOrDefault("data_type", ""));
            col.put("columnSize", meta.get("data_length") instanceof Number ? ((Number) meta.get("data_length")).intValue() : 0);
            col.put("decimalDigits", meta.get("data_scale") instanceof Number ? ((Number) meta.get("data_scale")).intValue() : 0);
            col.put("remarks", meta.getOrDefault("metadata_memo", ""));
            // comment：优先取 metadata_name（Excel 导入/左侧元数据的中文注释），回退 metadata_memo
            String cn = meta.getOrDefault("metadata_name", "") == null ? "" : meta.get("metadata_name").toString();
            if (cn.isEmpty()) cn = meta.getOrDefault("metadata_memo", "") == null ? "" : meta.get("metadata_memo").toString();
            col.put("comment", cn);
            col.put("metadata_name", meta.getOrDefault("metadata_name", ""));
            columns.add(col);
        }
        // 按排序号（可选）
        columns.sort(Comparator.comparingInt(m -> ((Number) m.getOrDefault("metadata_seq", 0)).intValue()));
        return columns;
    }


}