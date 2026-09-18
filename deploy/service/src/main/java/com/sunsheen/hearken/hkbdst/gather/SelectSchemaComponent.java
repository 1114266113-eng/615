package com.sunsheen.hearken.hkbdst.gather;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import lombok.extern.slf4j.Slf4j;

/**
 * 获取连接的可用模式(schema)列表，供「数据源连接管理」在 PG / 人大金仓 下选择模式名。
 * PG 系的 db_schema 存的是库名，模式名单独存 db_public；本构件直连目标库查 pg_namespace，仅 PG 系支持。
 */
@Service("SelectSchemaComponent")
@BixComponentPackage(dirname = "hkbdst/gather", type = "SYSTEM")
@Slf4j
public class SelectSchemaComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("GetDatabaseConnectionByIdComponent")
    IDataPort connectionById;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "SelectSchemaComponent", memo = "获取 PG / 人大金仓 连接的可用模式(schema)列表", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "connectId", comment = "连接id")
    })
    @Returns({@ReturnItem(type = "java.util.List", name = "schemas", comment = "可用模式列表，元素含 schema_name / is_default")})
    public Object run(Map param) {
        String connectId = str(param.get("connectId"));
        if (isBlank(connectId)) {
            throw new RuntimeException("连接id不能为空");
        }

        Map<String, Object> connectInfo = selectConnect(connectId);
        String databaseType = str(connectInfo.get("database_type"));
        if (!isPostgresLike(databaseType)) {
            // 非 PG 系：达梦/Oracle 用 owner=登录用户名，MySQL/SQLServer 无 schema 概念，无需前端选择
            log.warn("连接[{}]类型[{}]不支持模式列表查询，仅 PostgreSQL / 人大金仓 支持", connectId, databaseType);
            return new ArrayList<Map<String, Object>>();
        }

        Map<String, Object> connParam = new HashMap<>();
        connParam.put("connectId", connectId);
        connParam.putAll(connectInfo);
        Map connResult = (Map) connectionById.run(connParam);
        Connection connection = connResult == null ? null : (Connection) connResult.get("connection");
        if (connection == null) {
            throw new RuntimeException("获取 " + databaseType + " 连接失败，connectId:" + connectId);
        }

        List<Map<String, Object>> schemas = querySchemas(connection, connectId);
        log.info("连接[{}]（{}）查询到 {} 个模式", connectId, databaseType, schemas.size());
        return schemas;
    }

    /**
     * 查询可用模式：过滤系统模式（pg_catalog / information_schema / pg_toast* / pg_temp*），
     * 并把 PG 系的默认模式 public 排在最前，便于前端默认选中。
     */
    private List<Map<String, Object>> querySchemas(Connection connection, String connectId) {
        // 不关闭 connection：它由连接管理组件缓存与复用（与 SelectTargetComponent / SelectTableColumnsComponent 一致）
        String sql = "SELECT nspname AS schema_name "
                + "FROM pg_catalog.pg_namespace "
                + "WHERE nspname NOT IN ('pg_catalog', 'information_schema') "
                + "AND nspname NOT LIKE 'pg_toast%' "
                + "AND nspname NOT LIKE 'pg_temp%' "
                + "ORDER BY (nspname = 'public') DESC, nspname";
        List<Map<String, Object>> schemas = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String schemaName = str(rs.getString("schema_name"));
                if (isBlank(schemaName)) {
                    continue;
                }
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("schema_name", schemaName);
                item.put("is_default", "public".equals(schemaName) ? "1" : "0");
                schemas.add(item);
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询模式列表失败（connectId:" + connectId + "）：" + e.getMessage(), e);
        }
        return schemas;
    }

    /** 按 connectId 取连接配置（含 database_type / db_public 等） */
    private Map<String, Object> selectConnect(String connectId) {
        Map<String, Object> queryParam = new HashMap<>();
        queryParam.put("dataId", "StructuredGather.selectConfigById");
        queryParam.put("connectId", connectId);
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(queryParam);
        if (list == null || list.isEmpty()) {
            throw new RuntimeException("未找到对应的连接配置，connectId:" + connectId);
        }
        return list.get(0);
    }

    /** PostgreSQL 系（含人大金仓：金仓兼容 pg_catalog）。关键字包含匹配，容忍字典文本写法差异 */
    private boolean isPostgresLike(String databaseType) {
        String type = str(databaseType).toLowerCase();
        return type.contains("postgres") || type.contains("pgsql") || type.contains("kingbase");
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
