package com.sunsheen.hearken.bdst.external.api;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 获取「数据按需获取」固定调用 URL 构件
 * 调用本构件时，先把查询（dmString）固化为 DM 文件持久化到服务器 DM 目录，
 * 再返回该资料集的固定调用 URL 与 DM 文件地址（$DM_String）。
 * 之后外部系统可携带 $DM_String（DM 文件路径）直接调用 DataOnDemand 取数，无需再传 SQL。
 *
 * 请求方式 POST /json/DataOnDemandMeta.json
 * 请求体:
 *   {
 *     "rescatalog_id": "资料集ID（必填）",
 *     "dmString": "查询内容（SQL/Cypher/ES DSL）",
 *     "dataId": "固定查询标识 namespace.id（可选，不传按资料集自动生成固定标识）"
 *   }
 */
@Service("DataOnDemandMetaComponent")
@Slf4j
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class DataOnDemandMetaComponent extends ABaseComponent {

    /** 非结构化资源目录的资料集类型码（bdst_rescatalog.rescatalog_type） */
    private static final String RESCATALOG_TYPE_UNSTRUCTURED = "02";

    /** 非结构化数据行所在表（平台默认库） */
    private static final String UNSTRUCTURED_TABLE = "bdst_rescatalog_file";

    /** 非结构化数据行所在库的 db_schema 标识 */
    private static final String UNSTRUCTURED_DB_SCHEMA = "hkbdst-db";

    /** 非结构化固定使用的平台默认数据源名 */
    private static final String UNSTRUCTURED_PERSISTENCE_UNIT = "default";

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("DaoEngine")
    IDataPort daoEngineComponent;

    @Override
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "DataOnDemandMetaComponent", memo = "获取数据按需获取固定URL（持久化DM并返回$DM_String地址）", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID（必填）"),
        @ParamItem(type = "java.lang.String", name = "dmString", comment = "查询内容（SQL/Cypher/ES DSL）"),
        @ParamItem(type = "java.lang.String", name = "dataId", comment = "固定查询标识namespace.id（可选，不传按资料集自动生成固定标识）")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集类型、固定URL、固定dataId、DM文件地址($DM_String)与调用示例")
    })
    public Object run(Map param) {
        String rescatalogId = param.get("rescatalog_id") == null ? null : param.get("rescatalog_id").toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传（资料集ID）");
        }

        // 查询内容：dmString 为核心，兼容 query/sql
        String dmString = param.get("dmString") == null ? null : param.get("dmString").toString();
        if (dmString == null || dmString.trim().isEmpty()) {
            dmString = param.get("query") == null ? null : param.get("query").toString();
        }
        if (dmString == null || dmString.trim().isEmpty()) {
            dmString = param.get("sql") == null ? null : param.get("sql").toString();
        }
        if (dmString == null || dmString.trim().isEmpty()) {
            throw new RuntimeException("参数 dmString 必传（查询内容，可兼容 query/sql）");
        }

        // 查询资料集目标库配置
        Map<String, Object> targetDb = getTargetDbConfig(rescatalogId);
        if (targetDb == null) {
            throw new RuntimeException("未找到 rescatalog_id=" + rescatalogId + " 的资料集配置");
        }

        // 非结构化资料集：数据行存于平台默认库(default)的 bdst_rescatalog_file 表，无目标库连接配置，
        // 因此需在 database_type 校验之前单独分支处理，落盘 DM 时固定使用 default 数据源
        if (isUnstructured(targetDb)) {
            String dataIdUn = param.get("dataId") == null ? null : param.get("dataId").toString();
            if (dataIdUn != null && dataIdUn.trim().isEmpty()) {
                dataIdUn = null;
            }
            if (dataIdUn == null) {
                dataIdUn = "customsql.on_demand_" + rescatalogId;
            }
            if (!dataIdUn.contains(".")) {
                throw new RuntimeException("dataId 格式错误，应为 namespace.id");
            }
            String namespaceUn = dataIdUn.substring(0, dataIdUn.indexOf("."));
            String idUn = dataIdUn.substring(dataIdUn.indexOf(".") + 1);

            String dmContent = buildDmContent(namespaceUn, idUn, dmString, UNSTRUCTURED_PERSISTENCE_UNIT);
            String dmFileUn = persistDm(namespaceUn, idUn, dmContent);
            log.info("DataOnDemandMeta 非结构化持久化 DM 文件 dataId={}, file={}", dataIdUn, dmFileUn);

            String fixedUrlUn = "/sunsheen_system/service/json/DataOnDemand.json";
            Map<String, Object> resultUn = new HashMap<>();
            resultUn.put("rescatalog_id", rescatalogId);
            resultUn.put("rescatalog_name", targetDb.get("table_name"));
            resultUn.put("rescatalog_type", targetDb.get("rescatalog_type"));
            resultUn.put("target_type", "unstructured");
            resultUn.put("target_type_name", "非结构化资料集");
            resultUn.put("target_schema", UNSTRUCTURED_DB_SCHEMA);
            resultUn.put("table_code", UNSTRUCTURED_TABLE);
            resultUn.put("fixed_url", fixedUrlUn);
            resultUn.put("fixed_data_id", dataIdUn);
            resultUn.put("$DM_String", dmFileUn);

            Map<String, Object> callExampleUn = new HashMap<>();
            callExampleUn.put("method", "POST");
            callExampleUn.put("url", fixedUrlUn);
            Map<String, Object> bodyUn = new HashMap<>();
            bodyUn.put("rescatalog_id", rescatalogId);
            bodyUn.put("dataId", dataIdUn);
            bodyUn.put("$DM_String", dmFileUn);
            callExampleUn.put("body", bodyUn);
            resultUn.put("call_example", callExampleUn);
            return resultUn;
        }

        String targetType = targetDb.get("database_type") == null ? "" : targetDb.get("database_type").toString();
        if (targetType.isEmpty()) {
            throw new RuntimeException("资料集目标库类型为空");
        }
        String lowerType = targetType.toLowerCase();
        String tableCode = targetDb.get("table_code") == null ? "" : targetDb.get("table_code").toString();

        // 固定查询标识：优先用调用方传入的 dataId（需含点），否则按资料集自动生成固定标识
        String dataId = param.get("dataId") == null ? null : param.get("dataId").toString();
        if (dataId != null && dataId.trim().isEmpty()) {
            dataId = null;
        }
        if (dataId == null) {
            dataId = "customsql.on_demand_" + rescatalogId;
        }
        if (!dataId.contains(".")) {
            throw new RuntimeException("dataId 格式错误，应为 namespace.id");
        }
        String namespace = dataId.substring(0, dataId.indexOf("."));
        String id = dataId.substring(dataId.indexOf(".") + 1);

        // 固定调用端点
        String fixedUrl = "/sunsheen_system/service/json/DataOnDemand.json";

        // 对关系型目标库：持久化 DM 文件，得到 DM 文件地址（即 $DM_String 值）
        String dmFile = null;
        if (isRelationalDb(lowerType)) {
            String persistenceUnit = resolvePersistenceUnit(targetDb);
            String dmContent = buildDmContent(namespace, id, dmString, persistenceUnit);
            dmFile = persistDm(namespace, id, dmContent);
            log.info("DataOnDemandMeta 持久化 DM 文件 dataId={}, file={}", dataId, dmFile);
        } else {
            // Neo4j/ES 走连接透传/查询DSL，不落 DM 文件；仍返回 URL 供调用方带 dmString 取数
            log.info("DataOnDemandMeta 目标库类型[{}] 不落 DM 文件，调用时需携带 dmString", lowerType);
        }

        // 组装返回
        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("rescatalog_name", targetDb.get("table_name"));
        result.put("rescatalog_type", targetDb.get("rescatalog_type"));
        result.put("target_type", lowerType);
        result.put("target_type_name", getTypeName(lowerType));
        result.put("table_code", tableCode);
        result.put("fixed_url", fixedUrl);
        result.put("fixed_data_id", dataId);
        result.put("$DM_String", dmFile); // DM 文件地址，供取数接口直接引用持久化 DM

        // 完整调用示例
        Map<String, Object> callExample = new HashMap<>();
        callExample.put("method", "POST");
        callExample.put("url", fixedUrl);
        Map<String, Object> body = new HashMap<>();
        body.put("rescatalog_id", rescatalogId);
        body.put("dataId", dataId);
        if (dmFile != null) {
            body.put("$DM_String", dmFile); // 直接引用持久化 DM 文件
        } else {
            body.put("dmString", dmString);
        }
        callExample.put("body", body);
        result.put("call_example", callExample);
        return result;
    }

    /**
     * 持久化 DM 文件到服务器 DM 目录，返回该文件的绝对路径（即 $DM_String 值）
     */
    private String persistDm(String namespace, String id, String dmContent) {
        try {
            String dirPath = getDmDir();
            File dir = new File(dirPath);
            if (!dir.exists() && !dir.mkdirs()) {
                throw new RuntimeException("创建DM存储目录失败: " + dirPath);
            }
            String dataId = namespace + "." + id;
            File dmFile = new File(dir, dataId.replace(".", "_") + ".dm");
            Files.write(Paths.get(dmFile.getAbsolutePath()), dmContent.getBytes(StandardCharsets.UTF_8));
            return dmFile.getAbsolutePath();
        } catch (Exception e) {
            log.error("持久化DM文件失败", e);
            throw new RuntimeException("持久化DM文件失败: " + e.getMessage(), e);
        }
    }

    /**
     * 目标库类型中文名
     */
    private String getTypeName(String lowerType) {
        if (isRelationalDb(lowerType)) {
            return "关系型数据库";
        } else if ("neo4j".equals(lowerType)) {
            return "Neo4j图数据库";
        } else if ("elasticsearch".equals(lowerType)) {
            return "Elasticsearch";
        }
        return lowerType;
    }

    /**
     * 判断是否为非结构化资料集
     */
    private boolean isUnstructured(Map<String, Object> targetDb) {
        Object t = targetDb.get("rescatalog_type");
        return t != null && RESCATALOG_TYPE_UNSTRUCTURED.equals(t.toString());
    }

    /**
     * 判断是否为关系型数据库
     */
    private boolean isRelationalDb(String databaseType) {
        return "mysql".equals(databaseType) || "oracle".equals(databaseType)
                || "postgresql".equals(databaseType) || "sqlserver".equals(databaseType);
    }

    /**
     * 关系型数据库数据源名映射（与 DataOnDemand 一致）
     */
    private String resolvePersistenceUnit(Map<String, Object> targetDb) {
        String dbSchema = targetDb.get("db_schema") == null ? "" : targetDb.get("db_schema").toString();
        if (dbSchema.isEmpty()) {
            throw new RuntimeException("资料集目标库未配置 db_schema，无法定位数据源");
        }
        switch (dbSchema.toLowerCase()) {
            case "hkbdst-db":
                return "default";
            case "hkbdst-ods":
                return "hkbdstods";
            case "hkbdst-dm":
                return "hkbdstdm";
            case "hkbdst-dw":
                return "hkbdstdw";
            case "cds_pro":
                return "cdspro";
            default:
                throw new RuntimeException("暂不支持的数据源(db_schema=" + dbSchema + ")，请在 application-dev.yml 配置对应数据源");
        }
    }

    /**
     * 读取 DM 存储目录
     */
    private String getDmDir() {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", "SqlDm.dir");
        Object text = daoEngineComponent.executeFunc("getText", param);
        if (text == null || text.toString().trim().isEmpty()) {
            throw new RuntimeException("未配置DM存储目录(dataId=SqlDm.dir)");
        }
        return text.toString().trim();
    }

    /**
     * 生成 HK6.0 DM 文件内容
     */
    private String buildDmContent(String namespace, String id, String sql, String persistenceUnit) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<sqlMap namespace=\"").append(namespace).append("\">\n");
        sb.append("    <database id=\"").append(id).append("\" resultMap=\"java.util.HashMap\"");
        if (persistenceUnit != null && !persistenceUnit.isEmpty()) {
            sb.append(" persistenceUnit=\"$P.persistenceUnit\"");
        }
        sb.append(" description=\"数据按需获取\">\n");
        sb.append("        <![CDATA[\n");
        sb.append(sql).append("\n");
        sb.append("        ]]>\n");
        sb.append("    </database>\n");
        sb.append("</sqlMap>\n");
        return sb.toString();
    }

    /**
     * 查询资料集的目标库配置
     */
    private Map<String, Object> getTargetDbConfig(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectTargetDbConfig");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list != null && !list.isEmpty()) {
            return list.get(0);
        }
        return null;
    }
}
