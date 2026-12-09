package com.sunsheen.hearken.hkbdst.clean.service;

import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sunsheen.hearken.dev.dao.jform.database.DynamicDataSourceConfig;
import com.sunsheen.hearken.hkbdst.clean.api.FlightControlCleanRule;
import com.sunsheen.hearken.hkbdst.dedup.service.DedupJsonTableService;

/**
 * 复杂清洗规则服务。
 *
 * <p>负责规则 jar 的上传校验、元数据维护（BDST_CLEAN_RULE）、
 * 以及执行时读取 flight_control_data、调用 jar 内规则实现并回写清洗结果表。
 */
@Service
public class ComplexRuleService {

    private static final Logger log = LoggerFactory.getLogger(ComplexRuleService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 新库业务主库持久化单元名 */
    private static final String BIZ_PERSISTENCE_UNIT = "hkbdstdb";
    /** 系统主库持久化单元名，作为回退 */
    private static final String DEFAULT_PERSISTENCE_UNIT = "default";
    /** 规则 jar 内声明实现类的配置文件 */
    private static final String RULE_PROPERTIES = "META-INF/clean-rule.properties";
    /** 复杂规则清洗的源表 */
    private static final String SOURCE_TABLE = "flight_control_data";
    /** 上传 jar 大小上限：50MB（与 spring.servlet.multipart.max-file-size 保持一致） */
    private static final long MAX_JAR_SIZE = 50L * 1024 * 1024;

    /** 状态：启用 */
    public static final String STATUS_ENABLED = "20";
    /** 状态：停用 */
    public static final String STATUS_DISABLED = "00";

    @Value("${hkbdst.clean.rule.upload-dir:./data/complex-rules}")
    private String uploadDir;

    @Autowired
    private DynamicDataSourceConfig dataSources;

    @Autowired
    private DedupJsonTableService dedupJsonTableService;

    /** 规则 jar 的类加载器缓存：ruleId#version */
    private final Map<String, URLClassLoader> classLoaderCache = new ConcurrentHashMap<>();

    // ==================== 规则维护 ====================

    /** 查询规则列表，可按名称/编码模糊过滤、按适用场景过滤，可只查启用规则（画布构件库使用） */
    public List<Map<String, Object>> list(String keyword, boolean enabledOnly, String scene) {
        StringBuilder sql = new StringBuilder(
                "SELECT RULE_ID, RULE_NAME, DESCRIPTION, JAR_NAME, JAR_PATH, JAR_SIZE, VERSION, "
                        + "IMPL_CLASS, SCENES, CATEGORY, TARGET_TABLE, STATUS, CREATION_DATE, LAST_UPDATED_DATE "
                        + "FROM BDST_CLEAN_RULE WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (RULE_NAME LIKE ? OR JAR_NAME LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            args.add(like);
            args.add(like);
        }
        if (enabledOnly) {
            sql.append(" AND STATUS = ?");
            args.add(STATUS_ENABLED);
        }
        if (scene != null && !scene.trim().isEmpty()) {
            // 未配置场景的历史规则视为全部场景可用
            sql.append(" AND (SCENES IS NULL OR SCENES = '' OR SCENES LIKE ?)");
            args.add("%" + scene.trim() + "%");
        }
        sql.append(" ORDER BY LAST_UPDATED_DATE DESC");
        List<Map<String, Object>> rows = jdbc().queryForList(sql.toString(), args.toArray());
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            result.add(lowerKeys(row));
        }
        return result;
    }

    /** 按 ID 查询规则 */
    public Map<String, Object> get(String ruleId) {
        if (ruleId == null || ruleId.trim().isEmpty()) {
            return null;
        }
        List<Map<String, Object>> rows = jdbc().queryForList(
                "SELECT RULE_ID, RULE_NAME, DESCRIPTION, JAR_NAME, JAR_PATH, JAR_SIZE, VERSION, "
                        + "IMPL_CLASS, SCENES, CATEGORY, TARGET_TABLE, STATUS, CREATION_DATE, LAST_UPDATED_DATE "
                        + "FROM BDST_CLEAN_RULE WHERE RULE_ID = ?", ruleId.trim());
        return rows.isEmpty() ? null : lowerKeys(rows.get(0));
    }

    /** 规则输出目标表（数据编排规则节点保存时使用） */
    public String targetTable(String ruleId) {
        if (ruleId == null || ruleId.trim().isEmpty()) {
            return "";
        }
        List<Map<String, Object>> rows = jdbc().queryForList(
                "SELECT TARGET_TABLE FROM BDST_CLEAN_RULE WHERE RULE_ID = ?", ruleId.trim());
        if (rows.isEmpty()) {
            return "";
        }
        Object value = rows.get(0).get("TARGET_TABLE");
        return value == null ? "" : String.valueOf(value).trim();
    }

    /** 删除规则（仅删除登记记录，jar 文件保留在磁盘便于排查） */
    public void delete(String ruleId) {
        if (get(ruleId) == null) {
            throw new RuntimeException("规则不存在：" + ruleId);
        }
        jdbc().update("DELETE FROM BDST_CLEAN_RULE WHERE RULE_ID = ?", ruleId.trim());
        // 关闭并移除该规则的类加载器，避免占用 jar 文件
        for (String key : new ArrayList<>(classLoaderCache.keySet())) {
            if (key.startsWith(ruleId.trim() + "#")) {
                closeLoader(classLoaderCache.remove(key));
            }
        }
        log.info("复杂规则已删除 ruleId={}", ruleId);
    }

    /** 启用 / 停用规则 */
    public void updateStatus(String ruleId, String status) {
        if (!STATUS_ENABLED.equals(status) && !STATUS_DISABLED.equals(status)) {
            throw new RuntimeException("非法的状态值：" + status);
        }
        if (get(ruleId) == null) {
            throw new RuntimeException("规则不存在：" + ruleId);
        }
        jdbc().update("UPDATE BDST_CLEAN_RULE SET STATUS = ?, LAST_UPDATED_DATE = ? WHERE RULE_ID = ?",
                status, now(), ruleId.trim());
    }

    // ==================== 上传 ====================

    /**
     * 上传规则 jar：校验 jar 内实现类后落盘并写入规则表。
     *
     * @param file        上传的 jar
     * @param ruleName    规则名称（为空时取 jar 内配置或文件名）
     * @param description 说明
     * @param ruleId      传值时表示更新已有规则（版本号 +1）
     */
    public Map<String, Object> upload(MultipartFile file, String ruleName, String description,
                                      String scenes, String category, String ruleId) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("请选择要上传的 jar 文件");
        }
        if (file.getSize() > MAX_JAR_SIZE) {
            throw new RuntimeException("jar 文件不能超过 50MB");
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.toLowerCase().endsWith(".jar")) {
            throw new RuntimeException("仅支持上传 .jar 文件");
        }
        originalName = new File(originalName).getName();
        String safeName = originalName.replaceAll("[\\\\/:*?\"<>|]", "_");

        Map<String, Object> exists = get(ruleId);
        String id = exists == null ? "rule_" + System.currentTimeMillis() : ruleId.trim();
        int version = exists == null ? 1 : intValue(exists.get("version")) + 1;

        File versionDir = new File(uploadDir, id + File.separator + "v" + version);
        if (!versionDir.exists() && !versionDir.mkdirs()) {
            throw new RuntimeException("创建规则存储目录失败：" + versionDir.getAbsolutePath());
        }
        File dest = new File(versionDir, safeName).getAbsoluteFile();
        try {
            file.transferTo(dest);
            if (!dest.isFile() || dest.length() <= 0) {
                throw new RuntimeException("jar 文件写入失败：" + dest.getAbsolutePath());
            }
            Properties props = readRuleProperties(dest);
            String implClass = props.getProperty("implClass", "").trim();
            if (implClass.isEmpty()) {
                throw new RuntimeException("jar 包中 " + RULE_PROPERTIES + " 未配置 implClass");
            }
            validateImplClass(dest, implClass);
            String finalName = ruleName == null || ruleName.trim().isEmpty()
                    ? defaultRuleName(props, originalName)
                    : ruleName.trim();
            String desc = description == null ? "" : description.trim();
            String sceneText = scenes == null ? "" : scenes.trim();
            String categoryText = category == null || category.trim().isEmpty()
                    ? "数据清洗" : category.trim();
            String now = now();
            long size = dest.length();

            if (exists == null) {
                jdbc().update("INSERT INTO BDST_CLEAN_RULE (RULE_ID, RULE_NAME, DESCRIPTION, JAR_NAME, JAR_PATH, "
                                + "JAR_SIZE, VERSION, IMPL_CLASS, SCENES, CATEGORY, STATUS, CREATION_DATE, "
                                + "LAST_UPDATED_DATE) "
                                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                        id, finalName, desc, originalName, dest.getAbsolutePath(), size, version,
                        implClass, sceneText, categoryText, STATUS_ENABLED, now, now);
            } else {
                jdbc().update("UPDATE BDST_CLEAN_RULE SET RULE_NAME=?, DESCRIPTION=?, JAR_NAME=?, JAR_PATH=?, "
                                + "JAR_SIZE=?, VERSION=?, IMPL_CLASS=?, SCENES=?, CATEGORY=?, LAST_UPDATED_DATE=? "
                                + "WHERE RULE_ID=?",
                        finalName, desc, originalName, dest.getAbsolutePath(), size, version,
                        implClass, sceneText, categoryText, now, id);
                // 旧版本类加载器失效
                for (String key : new ArrayList<>(classLoaderCache.keySet())) {
                    if (key.startsWith(id + "#")) {
                        closeLoader(classLoaderCache.remove(key));
                    }
                }
            }
            log.info("复杂规则上传成功 ruleId={}, version={}, implClass={}, path={}",
                    id, version, implClass, dest.getAbsolutePath());
            Map<String, Object> result = get(id);
            result.put("msg", "规则上传成功");
            return result;
        } catch (RuntimeException e) {
            // 校验失败时清理本次写入的文件，避免留下无效版本
            deleteQuietly(dest.getParentFile());
            throw e;
        } catch (Exception e) {
            deleteQuietly(dest.getParentFile());
            throw new RuntimeException("规则上传失败：" + e.getMessage(), e);
        }
    }

    /**
     * 仅修改规则名称与说明，不重新上传 jar。
     */
    public Map<String, Object> updateMeta(String ruleId, String ruleName, String description,
                                          String scenes, String category) {
        Map<String, Object> exists = get(ruleId);
        if (exists == null) {
            throw new RuntimeException("规则不存在：" + ruleId);
        }
        String name = ruleName == null ? "" : ruleName.trim();
        if (name.isEmpty()) {
            throw new RuntimeException("规则名称不能为空");
        }
        String categoryText = category == null || category.trim().isEmpty()
                ? "数据清洗" : category.trim();
        jdbc().update("UPDATE BDST_CLEAN_RULE SET RULE_NAME = ?, DESCRIPTION = ?, SCENES = ?, CATEGORY = ?, "
                        + "LAST_UPDATED_DATE = ? WHERE RULE_ID = ?",
                name, description == null ? "" : description.trim(),
                scenes == null ? "" : scenes.trim(), categoryText, now(), ruleId.trim());
        log.info("复杂规则信息更新 ruleId={}, ruleName={}", ruleId, name);
        return get(ruleId);
    }

    /** 读取 jar 内规则声明文件 */
    private Properties readRuleProperties(File jarFile) {
        try (JarFile jar = new JarFile(jarFile)) {
            JarEntry entry = jar.getJarEntry(RULE_PROPERTIES);
            if (entry == null) {
                throw new RuntimeException("jar 包中缺少 " + RULE_PROPERTIES
                        + "，请在该文件中配置 implClass=实现类全名");
            }
            Properties props = new Properties();
            try (InputStream in = jar.getInputStream(entry)) {
                props.load(in);
            }
            return props;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("读取 jar 包失败：" + e.getMessage(), e);
        }
    }

    /** 校验实现类存在且实现了 FlightControlCleanRule */
    private void validateImplClass(File jarFile, String implClass) {
        try (URLClassLoader loader = new URLClassLoader(
                new URL[]{jarFile.toURI().toURL()}, getClass().getClassLoader())) {
            Class<?> clazz = Class.forName(implClass, false, loader);
            if (!FlightControlCleanRule.class.isAssignableFrom(clazz)) {
                throw new RuntimeException("实现类 " + implClass
                        + " 未实现接口 com.sunsheen.hearken.hkbdst.clean.api.FlightControlCleanRule");
            }
            if (clazz.isInterface() || Modifier.isAbstract(clazz.getModifiers())) {
                throw new RuntimeException("实现类必须是可实例化的普通类：" + implClass);
            }
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("jar 中未找到实现类：" + implClass, e);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("校验规则实现类失败：" + e.getMessage(), e);
        }
    }

    private String defaultRuleName(Properties props, String originalName) {
        String name = props.getProperty("ruleName", "").trim();
        if (!name.isEmpty()) {
            return name;
        }
        return originalName.toLowerCase().endsWith(".jar")
                ? originalName.substring(0, originalName.length() - 4)
                : originalName;
    }

    // ==================== 规则执行 ====================

    /** 读取 flight_control_data 全部记录 */
    public List<Map<String, Object>> readFlightControlData() {
        for (String dsName : new String[]{"hkbdstods", DEFAULT_PERSISTENCE_UNIT, "hkbdstdm", "hkbdstdw"}) {
            DataSource ds = findDataSource(dataSources.getDataSources(), dsName);
            if (ds == null) {
                continue;
            }
            try {
                String tableName = resolveTableName(ds, SOURCE_TABLE);
                if (tableName == null) {
                    continue;
                }
                JdbcTemplate jt = new JdbcTemplate(ds);
                List<Map<String, Object>> rows = jt.query("SELECT * FROM " + quote(tableName),
                        (ResultSet rs) -> {
                            List<Map<String, Object>> list = new ArrayList<>();
                            ResultSetMetaData md = rs.getMetaData();
                            int columnCount = md.getColumnCount();
                            while (rs.next()) {
                                Map<String, Object> row = new LinkedHashMap<>();
                                for (int i = 1; i <= columnCount; i++) {
                                    row.put(md.getColumnLabel(i), readValue(rs.getObject(i)));
                                }
                                list.add(row);
                            }
                            return list;
                        });
                log.info("从数据源[{}]表 {} 读取 {} 条记录", dsName, tableName, rows == null ? 0 : rows.size());
                return rows == null ? new ArrayList<>() : rows;
            } catch (Exception e) {
                log.warn("从数据源[{}]读取 {} 失败：{}", dsName, SOURCE_TABLE, e.getMessage());
            }
        }
        throw new RuntimeException("未找到表 " + SOURCE_TABLE + " 或其所在数据源");
    }

    /** 执行单条复杂规则：加载 jar 并调用 clean 方法 */
    public List<Map<String, Object>> execute(String ruleId, List<Map<String, Object>> rows) {
        return execute(ruleId, rows, java.util.Collections.emptyMap());
    }

    /** 执行单条复杂规则（带流程节点参数，如相似度阈值 / 日期格式 / 检测字段） */
    public List<Map<String, Object>> execute(String ruleId, List<Map<String, Object>> rows,
                                             Map<String, Object> params) {
        Map<String, Object> rule = get(ruleId);
        if (rule == null) {
            throw new RuntimeException("复杂规则不存在：" + ruleId);
        }
        String ruleName = str(rule.get("rule_name"));
        if (!STATUS_ENABLED.equals(str(rule.get("status")))) {
            throw new RuntimeException("复杂规则已停用：" + ruleName);
        }
        File jarFile = new File(str(rule.get("jar_path")));
        if (!jarFile.isFile()) {
            throw new RuntimeException("规则 jar 文件不存在：" + jarFile.getAbsolutePath());
        }
        String implClass = str(rule.get("impl_class"));
        String cacheKey = ruleId + "#" + str(rule.get("version"));
        URLClassLoader loader;
        try {
            loader = classLoaderCache.computeIfAbsent(cacheKey, key -> {
                try {
                    return new URLClassLoader(new URL[]{jarFile.toURI().toURL()},
                            getClass().getClassLoader());
                } catch (Exception e) {
                    throw new RuntimeException("加载规则 jar 失败：" + e.getMessage(), e);
                }
            });
        } catch (RuntimeException e) {
            throw e;
        }
        try {
            Class<?> clazz = Class.forName(implClass, true, loader);
            FlightControlCleanRule impl = (FlightControlCleanRule) clazz.getDeclaredConstructor().newInstance();
            List<Map<String, Object>> result = impl.clean(rows == null ? new ArrayList<>() : rows,
                    params == null ? java.util.Collections.emptyMap() : params);
            return result == null ? new ArrayList<>() : result;
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("规则 jar 中未找到实现类：" + implClass, e);
        } catch (LinkageError e) {
            throw new RuntimeException("规则 jar 依赖缺失或版本不兼容：" + e.getMessage(), e);
        } catch (Exception e) {
            throw new RuntimeException("规则[" + ruleName + "]执行失败：" + e.getMessage(), e);
        }
    }

    /** 清洗结果写入独立清洗表 */
    public Map<String, Object> writeCleanTable(String tableName, List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) {
            throw new RuntimeException("复杂规则清洗后没有数据");
        }
        List<JsonNode> nodes = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            nodes.add(MAPPER.valueToTree(row));
        }
        return dedupJsonTableService.writeRecords(tableName, nodes);
    }

    // ==================== 表结构 / 数据源 ====================

    /** 在当前连接的 schema 下解析实际表名 */
    private String resolveTableName(DataSource ds, String tableCode) {
        try (Connection conn = ds.getConnection()) {
            DatabaseMetaData md = conn.getMetaData();
            String currentSchema = null;
            try {
                currentSchema = conn.getSchema();
            } catch (Exception ignore) {
                // 部分驱动不支持 getSchema
            }
            try (ResultSet rs = md.getTables(null, null, null, new String[]{"TABLE"})) {
                while (rs.next()) {
                    String tableName = rs.getString("TABLE_NAME");
                    if (tableName == null || !tableName.equalsIgnoreCase(tableCode)) {
                        continue;
                    }
                    String schema = rs.getString("TABLE_SCHEM");
                    if (currentSchema != null && schema != null && !schema.equalsIgnoreCase(currentSchema)) {
                        continue;
                    }
                    return tableName;
                }
            }
            return null;
        } catch (Exception e) {
            throw new RuntimeException("读取表结构失败：" + e.getMessage(), e);
        }
    }

    private Object readValue(Object value) throws SQLException {
        if (value instanceof Clob clob) {
            return clob.getSubString(1, (int) clob.length());
        }
        return value;
    }

    private DataSource findDataSource(Map<String, DataSource> all, String name) {
        if (all == null) {
            return null;
        }
        DataSource ds = all.get(name);
        if (ds != null) {
            return ds;
        }
        for (Map.Entry<String, DataSource> entry : all.entrySet()) {
            if (entry.getKey() != null && name.equalsIgnoreCase(entry.getKey().trim())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private JdbcTemplate jdbc() {
        return new JdbcTemplate(bizDataSource());
    }

    private DataSource bizDataSource() {
        Map<String, DataSource> all = dataSources.getDataSources();
        DataSource ds = findDataSource(all, BIZ_PERSISTENCE_UNIT);
        if (ds == null) {
            ds = findDataSource(all, DEFAULT_PERSISTENCE_UNIT);
        }
        if (ds == null) {
            throw new RuntimeException("未获取到新库业务主库数据源[name=" + BIZ_PERSISTENCE_UNIT + "]");
        }
        return ds;
    }

    private String quote(String name) {
        return "\"" + name + "\"";
    }

    // ==================== 工具方法 ====================

    private Map<String, Object> lowerKeys(Map<String, Object> row) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            result.put(entry.getKey() == null ? "" : entry.getKey().toLowerCase(), entry.getValue());
        }
        return result;
    }

    private int intValue(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(str(value));
        } catch (Exception e) {
            return 0;
        }
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }

    private String now() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
    }

    private void closeLoader(URLClassLoader loader) {
        if (loader == null) {
            return;
        }
        try {
            loader.close();
        } catch (Exception ignore) {
            // 关闭失败不影响业务
        }
    }

    private void deleteQuietly(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteQuietly(child);
            }
        }
        if (!file.delete()) {
            log.warn("清理上传文件失败：{}", file.getAbsolutePath());
        }
    }
}
