package com.sunsheen.hearken.hkbdst.api;
 
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import java.util.regex.Pattern;
 
import javax.sql.DataSource;

import com.sunsheen.hearken.hkbdst.dataimport.ExcelImportParseComponent;

import com.sunsheen.hearken.hkbdst.dataimport.ExcelImportSubmitComponent;
import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseDialect;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.hearken.hkbdst.dataimport.util.DataImportTargetResolver;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import cn.hutool.json.JSONUtil;

/**
 * 数据 API 接口 · 业务构件。
 *
 * <p>对外暴露一个端点 {@code POST /data/ApiComponent.json}，按请求体中的 {@code action}
 * 字段分发到测试运行 / 正式调用两条分支，与项目内 {@link ExcelImportParseComponent}、
 * {@link ExcelImportSubmitComponent} 同一套 ABaseComponent 写法：
 * <ul>
 *   <li>{@code action = "test"} —— 测试运行（不写库）。
 *       支持「按 api_id 加载配置」或「直接传入完整查询规范」两种入参。</li>
 *   <li>{@code action = "invoke"} —— 正式调用（写 {@code bdst_api_task}）。
 *       按 publish_state、IP 白名单校验 → 记录任务 → 解析目标库 → 执行查询 → 回写任务结果。</li>
 * </ul>
 *
 * <p>系统主库（应用元数据表 {@code bdst_api_interface / bdst_api_field / bdst_api_condition /
 * bdst_api_ip / bdst_api_task}）的读写均通过 {@code IDataPort} 走已有 dataId 配置完成；
 * 目标业务库的查询通过 Spring {@link JdbcTemplate} 包装 {@link DataSource} 实现。
 *
 * <p>WHERE 树 → SQL 全程使用 {@link PreparedStatement} 参数绑定，禁止字符串拼接值。
 * 字段名走 {@code ^[A-Za-z_][A-Za-z0-9_.]*$} 白名单 + {@link DatabaseDialect#quoteIdentifier} 双重保护。
 *
 * <p>异常处理遵循项目构件约定：业务错误直接抛 {@link RuntimeException}，
 * 不再以 {@code R<T>} 包装返回；前端通过 HTTP 错误响应（平台框架统一封装）做 catch。
 */
@Service("ApiComponent")
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class ApiComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(ApiComponent.class);

    /** 已发布接口的 publish_state 值 */
    private static final String PUBLISH_STATE_PUBLISHED = "20";

    /** 异步标记值（bdst_api_interface.async_flag = '10' 表示异步） */
    private static final String ASYNC_FLAG_ASYNC = "10";

    /** 分页启用标记值（bdst_api_interface.page_flag = '10' 表示启用分页） */
    private static final String PAGE_FLAG_ENABLED = "10";

    /** 字段名白名单：仅允许字母、数字、下划线、点（schema.table.col） */
    private static final Pattern FIELD_NAME_PATTERN = Pattern.compile("^[A-Za-z_][A-Za-z0-9_.]*$");

    /** 系统主库的 IDataPort：用 QueryDataForListComponent 走已有 dataId 读取应用元数据 */
    @Autowired
    @Qualifier("QueryDataForListComponent")
    private IDataPort queryDataForList;

    /** 系统主库的 IDataPort：用 SaveDataComponent 走已有 dataId 写入应用元数据（INSERT/UPDATE） */
    @Autowired
    @Qualifier("SaveDataComponent")
    private IDataPort saveData;

    /** 目标库解析器：复用项目已成熟的 connect_id → DataSource 解析逻辑 */
    @Autowired
    private DataImportTargetResolver targetResolver;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "ApiComponent", memo = "数据 API：测试运行 / 正式调用", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "action", comment = "业务分支：test 测试运行 / invoke 正式调用"),
        @ParamItem(type = "java.lang.String", name = "api_id", comment = "接口ID（按 api_id 加载配置时必传）"),
        @ParamItem(type = "java.lang.String", name = "data_layer", comment = "数据来源层：ODS / DW（body 路径）"),
        @ParamItem(type = "java.lang.String", name = "table", comment = "目标表（body 路径，等同 table_code）"),
        @ParamItem(type = "java.lang.String", name = "table_code", comment = "目标表（body 路径，与 table 二选一）"),
        @ParamItem(type = "java.lang.String", name = "format", comment = "输出格式：json / csv / xlsx（body 路径）"),
        @ParamItem(type = "java.lang.String", name = "output_format", comment = "输出格式（兼容字段）"),
        @ParamItem(type = "java.lang.String", name = "async_flag", comment = "异步标记：10 异步 / 00 同步"),
        @ParamItem(type = "java.util.List", name = "fields", comment = "输出字段列表（body 路径）"),
        @ParamItem(type = "java.util.Map", name = "page", comment = "分页：{ page_no, page_size }（body 路径）"),
        @ParamItem(type = "java.util.Map", name = "where", comment = "WHERE 树（body 路径，{field,op,value} 或 {logic,conditions:[]}）"),
        @ParamItem(type = "java.lang.String", name = "where_sql", comment = "自由文本 WHERE 片段（body 路径，直接拼到 WHERE 之后）"),
        @ParamItem(type = "java.lang.String", name = "query_head", comment = "查询前缀（SELECT...FROM...[JOIN...]，不含 WHERE），支持联表；为空时按 table+fields 自动生成"),
        @ParamItem(type = "java.lang.String", name = "connect_id", comment = "目标库连接ID（body 路径，留空按 table_code 反查）"),
        @ParamItem(type = "java.lang.String", name = "target_connect_id", comment = "目标库连接ID（兼容字段）"),
        @ParamItem(type = "java.util.Map", name = "params", comment = "调用方参数（invoke 路径，按 field_name 覆盖 condition_value）")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "测试 / 调用结果")
    })
    public Object run(Map param) {
        if (param == null) {
            throw new RuntimeException("请求体不能为空");
        }
        String action = str(param.get("action")).trim().toLowerCase();
        if ("test".equals(action)) {
            return testRun(param);
        }else {
            return invokeRun(param);
        }
    }

    // ============================ 1. 测试运行 ============================

    /**
     * 测试运行（不写库）。请求体二选一：
     * <ul>
     *   <li>{@code {"action":"test","api_id":"xxx"}} —— 按 api_id 加载接口配置</li>
     *   <li>{@code {"action":"test","data_layer":"ODS","table":"t_user","fields":["id","name"],
     *       "where":{...},"format":"json","page":{"page_no":1,"page_size":20},"async":false}}
     *       —— 直接使用请求体作为完整查询规范</li>
     * </ul> 
     *
     * <p>同步返回行数据列表（框架包成 {code,data:[...]}）；
     * 异步（async_flag='10'）只返回占位 {@code {task_id,status:'RUNNING'}}，不执行查询、不写库。
     */
    @SuppressWarnings("unchecked")
    private Object testRun(Map<String, Object> body) {

        ApiSpec spec;
        String apiId = str(body.get("api_id")).trim();
        // 测试弹窗可临时填写 :参数 值并实时改写筛选条件：统一收集 body 里的调用参数
        Map<String, Object> testParams = collectCallerParams(body);
        if (!apiId.isEmpty()) {
            spec = loadSpecByApiId(apiId);
            applyPageToSpec(spec, body);
            // 测试弹窗可能未保存就改了筛选条件 / 查询前缀：body 显式传入即覆盖（含清空）已保存配置
            Object bodyWhere = body.get("where_sql");
            if (bodyWhere != null) {
                spec.rawWhere = str(bodyWhere);
                // 防止已保存的 RAW 行再次生效：从条件行中剔除，body 的 where_sql 是唯一来源
                List<Map<String, Object>> rowsOnly = new ArrayList<>();
                for (Map<String, Object> r : spec.conditionRows) {
                    if (!isRawWhereRow(r)) {
                        rowsOnly.add(r);
                    }
                }
                spec.conditionRows = rowsOnly;
            }
            Object bodyHead = body.get("query_head");
            if (bodyHead != null) {
                spec.queryHead = str(bodyHead);
            }
            Object bodyFields = body.get("fields");
            if (bodyFields instanceof List && !((List<?>) bodyFields).isEmpty()) {
                spec.fields = new ArrayList<>();
                for (Object f : (List<?>) bodyFields) {
                    if (f != null && !f.toString().trim().isEmpty()) {
                        spec.fields.add(f.toString().trim());
                    }
                }
            }
        } else {
            spec = buildSpecFromBody(body);
        }

        // 测试异步模式：仅返回占位 task_id，不执行查询、不写库
        if (isAsyncSpec(spec)) {
            String taskId = newTaskId();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("task_id", taskId);
            data.put("status", "RUNNING");
            logger.info("测试运行（异步占位）：api_id={}, task_id={}", spec.apiId, taskId);
            return data;
        }

        // 同步测试：解析目标库 → 执行 SELECT → 返回行（:参数 用测试弹窗填写的值绑定）
        TargetDb target = resolveTargetDataSource(spec);
        SqlFragment whereSql = buildWhereSql(spec, testParams);

        int pageNo = spec.pageNo == null ? 1 : Math.max(1, spec.pageNo);
        int pageSize = spec.pageSize == null || spec.pageSize <= 0 ? 0 : spec.pageSize;
        boolean paginate = pageSize > 0;

        String selectSql = buildSelectSql(spec, whereSql, target.databaseType, paginate);

        List<Object> selectParams = new ArrayList<>(whereSql.params);
        if (paginate) {
            applyPaginationParams(selectParams, target.databaseType, pageNo, pageSize);
        }

        JdbcTemplate jt = new JdbcTemplate(target.dataSource);
        List<Map<String, Object>> rows = jt.queryForList(selectSql, selectParams.toArray());

        return rows;
    }

    // ============================ 2. 正式调用 ============================

    /**
     * 按表名定位最新已发布接口：table_code（可选 data_layer）命中后复用
     * {@link #invokeRun(Map)} 的发布校验 / IP 白名单 / 任务落库逻辑。
     *
     * @param dataLayer 数据来源层，ODS / DW，允许为空（为空时仅按表名匹配）
     * @param tableCode 目标表名（bdst_api_interface.table_code）
     * @param params    条件字段取值（key 为 condition 的 field_name），允许为 null
     * @param pageNo    页码，null 时按 1 处理
     * @param pageSize  每页条数，null 或 0 表示不分页
     */
    public Object invokeByTable(String dataLayer, String tableCode,
                                             Map<String, Object> params,
                                             Integer pageNo, Integer pageSize) {
        String apiId = resolvePublishedApiId(dataLayer, tableCode);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("action", "invoke");
        body.put("api_id", apiId);
        body.put("params", params == null ? Collections.emptyMap() : params);
        Map<String, Object> page = new LinkedHashMap<>();
        page.put("page_no", pageNo == null ? 1 : pageNo);
        page.put("page_size", pageSize == null ? 0 : pageSize);
        body.put("page", page);
        return invokeRun(body);
    }

    /** 按表名（可选数据层）取最新一个已发布接口的 api_id，取不到抛业务异常。 */
    private String resolvePublishedApiId(String dataLayer, String tableCode) {
        if (tableCode == null || tableCode.trim().isEmpty()) {
            throw new RuntimeException("table_code 不能为空");
        }
        Map<String, Object> param = new LinkedHashMap<>();
        param.put("dataId", "ApiInterface.selectPublishedApiIdByTableCode");
        param.put("table_code", tableCode.trim());
        if (dataLayer != null && !dataLayer.trim().isEmpty()) {
            param.put("data_layer", dataLayer.trim());
        }
        List<Map<String, Object>> rows = queryList(param);
        if (rows == null || rows.isEmpty()) {
            throw new RuntimeException("未找到已发布的接口：table_code=" + tableCode
                    + (dataLayer == null || dataLayer.trim().isEmpty() ? "" : ", data_layer=" + dataLayer));
        }
        return str(rows.get(0).get("api_id")).trim();
    }

    /** 分页参数合并：支持 body.page（POST JSON）、扁平 start/limit（GET query）、扁平 page_no/page_size 三种来源 */
    private void applyPageToSpec(ApiSpec spec, Map<String, Object> body) {
        // 1. POST JSON 路径：body.page = { page_no, page_size }
        Object pageRaw = body.get("page");
        if (pageRaw instanceof Map) {
            Map<?, ?> page = (Map<?, ?>) pageRaw;
            applyOne(spec, page.get("page_no"), page.get("page_size"));
        }
        // 2. GET query 路径：扁平 start / limit（覆盖优先级最高）
        applyOne(spec, body.get("start"), body.get("limit"));
        // 3. 兼容扁平 page_no / page_size
        applyOne(spec, body.get("page_no"), body.get("page_size"));
        // 4. 如果传了分页参数，强制开启分页（覆盖接口配置的 page_flag）
        if (spec.pageSize != null && spec.pageSize > 0) {
            spec.pageFlag = PAGE_FLAG_ENABLED;
        }
    }

    /** 把单个 page_no / page_size 值写入 spec，null 跳过 */
    private void applyOne(ApiSpec spec, Object no, Object size) {
        if (no != null) {
            try { spec.pageNo = Integer.parseInt(no.toString()); } catch (NumberFormatException ignore) {}
        }
        if (size != null) {
            try { spec.pageSize = Integer.parseInt(size.toString()); } catch (NumberFormatException ignore) {}
        }
    }

    /**
     * 正式调用（写 bdst_api_task）。
     *
     * <p>请求体：{@code {"action":"invoke","api_id":"xxx","params":{...}}}
     *
     * <p>流程：校验 publish_state='20' → 校验 IP 白名单 → 插入 running 任务 →
     * 解析目标库 + 执行查询 → 成功回写 success / 失败回写 failed。
     *
     * <p>调用方 IP 取自 {@link HttpServletRequest} 的 X-Forwarded-For（首个），回退到 getRemoteAddr。
     * 异步标记（async_flag='10'）当前实现先同步执行查询再回写任务结果并返回 RUNNING（任务结果已落库），
     * TODO：注入 taskExecutor 让查询真正异步执行，与 DatabaseStructuredGatherDataComponent 保持一致。
     */
    /** 调用参数集合：优先取 body.params 嵌套对象，并合并顶层扁平参数（GET query 风格），排除分页/路由等保留键 */
    @SuppressWarnings("unchecked")
    private Map<String, Object> collectCallerParams(Map<String, Object> body) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<String, Object> e : body.entrySet()) {
            if (!isReservedBodyKey(e.getKey())) {
                out.put(e.getKey(), e.getValue());
            }
        }
        if (body.get("params") instanceof Map) {
            out.putAll((Map<String, Object>) body.get("params"));
        }
        return out;
    }

    /** 框架级保留键：不参与 :字段 / $P.字段 / &P.字段 的参数解析 */
    private boolean isReservedBodyKey(String k) {
        return "action".equals(k) || "api_id".equals(k) || "params".equals(k) || "format".equals(k)
                || "start".equals(k) || "limit".equals(k) || "page_no".equals(k) || "page_size".equals(k)
                || "page".equals(k) || "async".equals(k) || "connect_id".equals(k)
                // 测试/联表 spec 结构键，不作为调用参数
                || "table".equals(k) || "table_code".equals(k) || "data_layer".equals(k) || "layer".equals(k)
                || "fields".equals(k) || "where".equals(k) || "where_sql".equals(k) || "query_head".equals(k)
                || "target_connect_id".equals(k) || "output_format".equals(k) || "async_flag".equals(k);
    }

    @SuppressWarnings("unchecked")
    private Object invokeRun(Map<String, Object> body) {
        String apiId = str(body.get("api_id")).trim();
        // 条件字段取值既支持 body.params 嵌套，也支持 GET 扁平 query 参数（如 ?test_int=5）
        Map<String, Object> params = collectCallerParams(body);
        String clientIp = resolveClientIp();
        String taskId = newTaskId();
        String userId = currentUserId();
        Timestamp now = new Timestamp(System.currentTimeMillis());

        if (apiId.isEmpty()) {
            throw new RuntimeException("api_id 不能为空");
        }

        ApiSpec spec = loadSpecByApiId(apiId);
        // POST JSON 调用 body.page 可覆盖 spec 默认分页参数
        applyPageToSpec(spec, body);

        // 1. 校验发布状态
        if (!PUBLISH_STATE_PUBLISHED.equals(spec.publishState)) {
            throw new RuntimeException("接口未发布或已下线");
        }

        // 2. IP 白名单（必须配置，未配置直接拒绝调用）
        List<String> whitelist = loadIpWhitelist(apiId);
        if (whitelist.isEmpty()) {
            logger.warn("IP 白名单未配置，拒绝调用：api_id={}, client_ip={}", apiId, clientIp);
            throw new RuntimeException("接口未配置 IP 白名单，禁止调用");
        }
        
        boolean allowed = false;
        for (String entry : whitelist) {
            if (ipMatches(clientIp, entry)) {
                allowed = true;
                break;
            }
        }
        if (!allowed) {
            logger.warn("IP 白名单拒绝：api_id={}, client_ip={}", apiId, clientIp);
            throw new RuntimeException("IP 不在白名单：" + clientIp);
        }

        // 3. 落库 running 任务
        insertTask(taskId, apiId, "running", JSONUtil.toJsonStr(params), now, userId);

        try {
            // 4. 解析目标库 + 执行查询
            TargetDb target = resolveTargetDataSource(spec);
            SqlFragment whereSql = buildWhereSql(spec, params);

            int pageNo = spec.pageNo == null ? 1 : Math.max(1, spec.pageNo);
            int pageSize = spec.pageSize == null || spec.pageSize <= 0 ? 0 : spec.pageSize;
            boolean paginate = PAGE_FLAG_ENABLED.equals(spec.pageFlag) && pageSize > 0;

            String selectSql = buildSelectSql(spec, whereSql, target.databaseType, paginate);
            String countSql = buildCountSql(spec, whereSql);

            List<Object> selectParams = new ArrayList<>(whereSql.params);
            if (paginate) {
                applyPaginationParams(selectParams, target.databaseType, pageNo, pageSize);
            }

            JdbcTemplate jt = new JdbcTemplate(target.dataSource);
            List<Map<String, Object>> rows = jt.queryForList(selectSql, selectParams.toArray());
            long rowCount = rows.size();

            long total;
            try {
                Long cnt = jt.queryForObject(countSql, Long.class, whereSql.params.toArray());
                total = cnt == null ? rowCount : cnt;
            } catch (Exception ce) {
                logger.warn("正式调用：COUNT 查询失败，使用行数作为 total", ce);
                total = rowCount;
            }

            // 5. 成功回写
            updateTaskSuccess(taskId, rowCount, new Timestamp(System.currentTimeMillis()));
            logger.info("正式调用成功：api_id={}, task_id={}, row_count={}", apiId, taskId, rowCount);

            // 6. 返回：异步返回 RUNNING 状态；同步直接返回行数据（框架 @WebRemote 会包成 {code,data:[...]}}
            if (ASYNC_FLAG_ASYNC.equals(spec.asyncFlag)) {
                Map<String, Object> asyncData = new LinkedHashMap<>();
                asyncData.put("task_id", taskId);
                asyncData.put("status", "RUNNING");
                asyncData.put("row_count", rowCount);
                return asyncData;
            }
            return rows;
        } catch (RuntimeException e) {
            logger.error("正式调用失败：api_id={}, task_id={}", apiId, taskId, e);
            safeUpdateTaskFailed(taskId, e.getMessage());
            throw e;
        } catch (Exception e) {
            logger.error("正式调用失败：api_id={}, task_id={}", apiId, taskId, e);
            safeUpdateTaskFailed(taskId, e.getMessage());
            throw new RuntimeException("正式调用失败：" + e.getMessage(), e);
        }
    }

    // ============================ API 规范加载 ============================

    /**
     * 按 api_id 加载完整规范：bdst_api_interface 主表 + bdst_api_field 字段
     * + bdst_api_condition 条件（保留扁平行，WHERE 树构建在 SQL 阶段递归处理）。
     * target_connect_id 通过 bdst_rescatalog 按 table_code 反查（与 DataImportTargetResolver 同口径）。
     */
    private ApiSpec loadSpecByApiId(String apiId) {
        Map<String, Object> param = new LinkedHashMap<>();
        param.put("dataId", "ApiInterface.selectApiById");
        param.put("api_id", apiId);
        List<Map<String, Object>> apiList = queryList(param);
        if (apiList == null || apiList.isEmpty()) {
            throw new RuntimeException("接口不存在：api_id=" + apiId);
        }
        Map<String, Object> api = apiList.get(0);

        ApiSpec spec = new ApiSpec();
        spec.apiId = apiId;
        spec.apiName = str(api.get("api_name"));
        spec.dataLayer = str(api.get("data_layer"));
        spec.tableCode = str(api.get("table_code"));
        spec.outputFormat = str(api.get("output_format"));
        spec.contentType = str(api.get("content_type"));
        spec.asyncFlag = str(api.get("async_flag"));
        spec.pageFlag = str(api.get("page_flag"));
        spec.publishState = str(api.get("publish_state"));

        // 字段
        Map<String, Object> fieldParam = new LinkedHashMap<>();
        fieldParam.put("dataId", "ApiInterface.selectFieldsByApiId");
        fieldParam.put("api_id", apiId);
        List<Map<String, Object>> fieldRows = queryList(fieldParam);
        List<String> fields = new ArrayList<>();
        if (fieldRows != null) {
            for (Map<String, Object> r : fieldRows) {
                String name = str(r.get("field_name"));
                if (!name.isEmpty()) {
                    fields.add(name);
                }
            }
        }
        spec.fields = fields;

        // 条件（扁平行，递归构建 WHERE 树）
        Map<String, Object> condParam = new LinkedHashMap<>();
        condParam.put("dataId", "ApiInterface.selectConditionsByApiId");
        condParam.put("api_id", apiId);
        spec.conditionRows = queryList(condParam);
        if (spec.conditionRows == null) {
            spec.conditionRows = Collections.emptyList();
        }

        // 查询前缀（SELECT...FROM...JOIN...，联表时由前端整段保存为 operator=SQLHEAD 的条件行）
        for (Map<String, Object> row : spec.conditionRows) {
            String op = str(row.get("operator")).toUpperCase();
            String fieldName = str(row.get("field_name"));
            if ("SQLHEAD".equals(op) || "__SQL_HEAD__".equals(fieldName)) {
                spec.queryHead = str(row.get("condition_value"));
                break;
            }
        }

        // 解析 target_connect_id：bdst_rescatalog 按 table_code 反查；
        // DW 内置库（hkbdstdw）不在资料集注册表，查不到时在 resolveTargetDataSource 中走内置数据源兜底
        spec.targetConnectId = lookupTargetConnectId(spec.tableCode);
        if (spec.targetConnectId.isEmpty() && !"DW".equalsIgnoreCase(spec.dataLayer)) {
            throw new RuntimeException(
                    "未找到目标库连接：api_id=" + apiId + ", table_code=" + spec.tableCode);
        }
        return spec;
    }

    /** 直接从请求体构建规范（无 api_id 的全量 spec 路径）。 */
    @SuppressWarnings("unchecked")
    private ApiSpec buildSpecFromBody(Map<String, Object> body) {
        ApiSpec spec = new ApiSpec();
        spec.apiId = str(body.get("api_id"));
        spec.dataLayer = str(body.get("data_layer"));
        spec.tableCode = str(body.get("table"));
        if (spec.tableCode.isEmpty()) {
            spec.tableCode = str(body.get("table_code"));
        }
        spec.outputFormat = str(body.get("format"));
        if (spec.outputFormat.isEmpty()) {
            spec.outputFormat = str(body.get("output_format"));
        }
        spec.asyncFlag = str(body.get("async_flag"));

        Object fieldsRaw = body.get("fields");
        if (fieldsRaw instanceof List) {
            spec.fields = new ArrayList<>();
            for (Object f : (List<?>) fieldsRaw) {
                if (f != null && !f.toString().trim().isEmpty()) {
                    spec.fields.add(f.toString().trim());
                }
            }
        }
        if (spec.fields == null || spec.fields.isEmpty()) {
            spec.fields = Collections.emptyList();
        }

        Object pageRaw = body.get("page");
        if (pageRaw instanceof Map) {
            Map<String, Object> page = (Map<String, Object>) pageRaw;
            Object pageNo = page.get("page_no");
            Object pageSize = page.get("page_size");
            if (pageNo instanceof Number) {
                spec.pageNo = ((Number) pageNo).intValue();
            } else if (pageNo != null) {
                try {
                    spec.pageNo = Integer.parseInt(pageNo.toString());
                } catch (NumberFormatException ignore) {
                    spec.pageNo = 1;
                }
            }
            if (pageSize instanceof Number) {
                spec.pageSize = ((Number) pageSize).intValue();
            } else if (pageSize != null) {
                try {
                    spec.pageSize = Integer.parseInt(pageSize.toString());
                } catch (NumberFormatException ignore) {
                    spec.pageSize = 0;
                }
            }
        }

        Object asyncRaw = body.get("async");
        if (asyncRaw instanceof Boolean) {
            spec.asyncFlag = ((Boolean) asyncRaw) ? ASYNC_FLAG_ASYNC : "";
        } else if (asyncRaw != null && "true".equalsIgnoreCase(asyncRaw.toString())) {
            spec.asyncFlag = ASYNC_FLAG_ASYNC;
        }

        spec.where = (Map<String, Object>) body.get("where");
        spec.rawWhere = str(body.get("where_sql"));
        spec.queryHead = str(body.get("query_head"));
        spec.targetConnectId = str(body.get("connect_id"));
        if (spec.targetConnectId.isEmpty()) {
            spec.targetConnectId = str(body.get("target_connect_id"));
        }
        if (spec.targetConnectId.isEmpty()) {
            // 按 table_code 反查 rescatalog 绑定的连接
            spec.targetConnectId = lookupTargetConnectId(spec.tableCode);
        }
        if (spec.targetConnectId.isEmpty() && !"DW".equalsIgnoreCase(spec.dataLayer)) {
            throw new RuntimeException("未提供 connect_id，且无法按 table_code 反查目标库连接");
        }
        if (spec.tableCode.isEmpty() && spec.queryHead.trim().isEmpty()) {
            throw new RuntimeException("table/table_code 不能为空");
        }
        spec.publishState = PUBLISH_STATE_PUBLISHED; // body 路径视为已发布（仅供测试，不写库）
        return spec;
    }

    /** 按 table_code 反查 bdst_rescatalog.target_connect_id（通过 ApiInterface.selectTargetConnectIdByTableCode dataId） */
    private String lookupTargetConnectId(String tableCode) {
        if (tableCode == null || tableCode.trim().isEmpty()) {
            return "";
        }
        Map<String, Object> param = new LinkedHashMap<>();
        param.put("dataId", "ApiInterface.selectTargetConnectIdByTableCode");
        param.put("table_code", tableCode.trim());
        List<Map<String, Object>> rows = queryList(param);
        if (rows != null && !rows.isEmpty()) {
            return str(rows.get(0).get("target_connect_id")).trim();
        }
        return "";
    }

    // ============================ 目标库解析 ============================

    /** 目标库描述：DataSource + DatabaseType。 */
    private static class TargetDb {
        final DataSource dataSource;
        final DatabaseType databaseType;

        TargetDb(DataSource dataSource, DatabaseType databaseType) {
            this.dataSource = dataSource;
            this.databaseType = databaseType;
        }
    }

    /**
     * 解析目标库。复用 DataImportTargetResolver：内部会通过
     * AddDatabaseConfigByIdComponent（读 db_config_connect 注册动态数据源）+ DynamicDataSourceConfig
     * 取回 DataSource，避免在本类重复写 DriverManager 直连造成连接泄漏。
     */
    private TargetDb resolveTargetDataSource(ApiSpec spec) {
        if (spec.targetConnectId == null || spec.targetConnectId.isEmpty()) {
            // DW 内置库（hkbdstdw）不在 db_config_connect / 资料集注册表：按内置持久化单元解析兜底
            if ("DW".equalsIgnoreCase(spec.dataLayer)) {
                DataImportTargetResolver.Target dwTarget = targetResolver.resolveDwRequired();
                return new TargetDb(dwTarget.getDataSource(), dwTarget.getDatabaseType());
            }
            throw new RuntimeException("目标库连接ID（target_connect_id）未解析到");
        }
        DataImportTargetResolver.Target target = targetResolver.resolve(spec.targetConnectId);
        return new TargetDb(target.getDataSource(), target.getDatabaseType());
    }

    /** 系统主库 DataSource 已不再直接使用，所有读写均通过 dataId 框架完成。 */

    // ============================ WHERE 树 → SQL ============================

    /** SQL 片段：SQL 文本（用 ? 占位）+ 绑定参数列表。不可变。 */
    private static final class SqlFragment {
        static final SqlFragment EMPTY = new SqlFragment("", Collections.emptyList());

        final String sql;
        final List<Object> params;

        SqlFragment(String sql, List<Object> params) {
            this.sql = sql == null ? "" : sql;
            this.params = params == null ? Collections.emptyList() : params;
        }

        boolean isEmpty() {
            return sql == null || sql.trim().isEmpty();
        }
    }

    /**
     * 构造 WHERE SQL：
     * <ul>
     *   <li>body 路径：spec.where 是树节点（{field,op,value} 叶子 或 {logic,conditions:[...]} 节点）</li>
     *   <li>api_id 路径：spec.conditionRows 是扁平行（含 parent_id/node_kind），先重建树再转换</li>
     * </ul>
     * 调用方 params 仅在 api_id 路径下用于覆盖 condition_value（按 field_name 匹配）。
     */
    /** 禁止改变 SQL 语态的关键字（DML/DDL/DCL/事务/执行/文件等），仅放行查询条件语句 */
    private static final Pattern FORBIDDEN_SQL_KEYWORDS = Pattern.compile(
            "(?i)\\b(insert|update|delete|drop|alter|truncate|create|replace|merge|rename|grant|revoke"
                    + "|commit|rollback|savepoint|begin|transaction|lock|unlock|exec|execute|call|declare"
                    + "|prepare|deallocate|into|outfile|dumpfile|load_file|xp_cmdshell|sleep|benchmark"
                    + "|waitfor|shutdown|union|set)\\b");

    /** 禁止的语句分隔/注释符 */
    private static final String[] FORBIDDEN_SQL_SYMBOLS = {";", "--", "/*", "*/"};

    /** 校验自由文本 where：禁止改变 SQL 语态的关键字与符号，只允许查询条件语句 */
    private void validateRawWhere(String whereSql) {
        String t = whereSql == null ? "" : whereSql.trim();
        for (String sym : FORBIDDEN_SQL_SYMBOLS) {
            if (t.contains(sym)) {
                throw new RuntimeException("筛选条件不允许包含符号：" + sym);
            }
        }
        // 仅允许 #if / #else / #end 模板指令，其余 '#'（含未支持的 #elseif）一律拒绝
        java.util.regex.Matcher hm = Pattern.compile("#([A-Za-z]*)").matcher(t);
        while (hm.find()) {
            String w = hm.group(1).toLowerCase();
            if (!"if".equals(w) && !"else".equals(w) && !"end".equals(w)) {
                throw new RuntimeException("筛选条件仅支持 #if / #else / #end 指令，不支持其他 # 用法");
            }
        }
        java.util.regex.Matcher m = FORBIDDEN_SQL_KEYWORDS.matcher(t);
        if (m.find()) {
            throw new RuntimeException("筛选条件不允许包含改变 SQL 语态的关键字：" + m.group(0));
        }
    }

    // ==================== 自由文本 where 模板渲染（平台 dm 同款写法） ====================

    /**
     * 渲染自由文本 where：先按 #if/#else/#end 条件块筛选，再绑定 :name 占位符、替换 &P.name 原文拼接。
     */
    private SqlFragment renderRawWhere(String template, Map<String, Object> callerParams) {
        Map<String, Object> p = callerParams == null ? Collections.emptyMap() : callerParams;
        return bindNamedParams(evalConditionBlocks(template, p), p);
    }

    /** 处理 #if (expr) ... #else ... #end 条件块；expr 支持 $P.字段 真值/空值比较，用 && 或 || 连接 */
    private String evalConditionBlocks(String tpl, Map<String, Object> p) {
        StringBuilder out = new StringBuilder();
        java.util.Deque<boolean[]> stack = new java.util.ArrayDeque<>();
        boolean active = true;
        int i = 0;
        int n = tpl.length();
        while (i < n) {
            char c = tpl.charAt(i);
            if (c == '#' && i + 1 < n && Character.isLetter(tpl.charAt(i + 1))) {
                int j = i + 1;
                while (j < n && Character.isLetter(tpl.charAt(j))) {
                    j++;
                }
                String word = tpl.substring(i + 1, j).toLowerCase();
                if ("if".equals(word)) {
                    int lp = j;
                    while (lp < n && Character.isWhitespace(tpl.charAt(lp))) {
                        lp++;
                    }
                    if (lp < n && tpl.charAt(lp) == '(') {
                        int rp = findCloseParen(tpl, lp);
                        if (rp > 0) {
                            boolean cond = active && evalExpr(tpl.substring(lp + 1, rp), p);
                            stack.push(new boolean[]{active, cond});
                            active = cond;
                            i = rp + 1;
                            continue;
                        }
                    }
                } else if ("else".equals(word)) {
                    if (!stack.isEmpty()) {
                        boolean[] top = stack.peek();
                        active = top[0] && !top[1];
                    }
                    i = j;
                    continue;
                } else if ("end".equals(word)) {
                    if (!stack.isEmpty()) {
                        active = stack.pop()[0];
                    }
                    i = j;
                    continue;
                }
            }
            if (active) {
                out.append(c);
            }
            i++;
        }
        return out.toString();
    }

    private int findCloseParen(String s, int openIdx) {
        int depth = 0;
        for (int i = openIdx; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '(') {
                depth++;
            } else if (ch == ')') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    /** 求值 #if 表达式：按 || 或 && 拆分原子，原子形如 $P.字段[ !=|== '值' ]，支持前置 ! */
    private boolean evalExpr(String expr, Map<String, Object> p) {
        String e = expr.trim();
        if (e.isEmpty()) {
            return false;
        }
        // 兼容 Velocity 风格逻辑词，统一归一成 && / || / !（整词匹配，避免误伤 order 这类列名）
        e = e.replaceAll("(?i)\\band\\b", "&&")
             .replaceAll("(?i)\\bor\\b", "||")
             .replaceAll("(?i)\\bnot\\b", "!");
        if (e.contains("||")) {
            for (String part : e.split("\\|\\|")) {
                if (evalAtom(part, p)) {
                    return true;
                }
            }
            return false;
        }
        for (String part : e.split("&&")) {
            if (!evalAtom(part, p)) {
                return false;
            }
        }
        return true;
    }

    private boolean evalAtom(String atom, Map<String, Object> p) {
        String a = atom.trim();
        boolean neg = false;
        if (a.startsWith("!")) {
            neg = true;
            a = a.substring(1).trim();
        }
        while (a.startsWith("(") && a.endsWith(")") && a.length() > 1) {
            a = a.substring(1, a.length() - 1).trim();
        }
        java.util.regex.Matcher m = Pattern
                .compile("^\\$P\\.([A-Za-z_][A-Za-z0-9_]*)\\s*(!=|==)\\s*('[^']*'|\"[^\"]*\"|[A-Za-z0-9_.\\-]+)$")
                .matcher(a);
        boolean res;
        if (m.matches()) {
            String actual = paramStr(p, m.group(1));
            String expected = stripQuotes(m.group(3));
            res = "==".equals(m.group(2)) ? actual.equals(expected) : !actual.equals(expected);
        } else {
            java.util.regex.Matcher sm = Pattern.compile("^\\$P\\.([A-Za-z_][A-Za-z0-9_]*)$").matcher(a);
            res = sm.matches() && !paramStr(p, sm.group(1)).isEmpty();
        }
        return neg != res;
    }

    private String stripQuotes(String s) {
        String v = s.trim();
        if (v.length() >= 2
                && ((v.startsWith("'") && v.endsWith("'")) || (v.startsWith("\"") && v.endsWith("\"")))) {
            return v.substring(1, v.length() - 1);
        }
        return v;
    }

    private String paramStr(Map<String, Object> p, String name) {
        Object v = p.get(name);
        return v == null ? "" : v.toString();
    }

    /** 把 :name 转成 JDBC 占位符并绑定调用参数；把 &P.name 用参数值原文拼接（拼接前校验，阻断注入） */
    private SqlFragment bindNamedParams(String sql, Map<String, Object> p) {
        StringBuilder sb = new StringBuilder();
        List<Object> params = new ArrayList<>();
        int i = 0;
        int n = sql.length();
        while (i < n) {
            char c = sql.charAt(i);
            if (c == '&' && i + 2 < n && sql.charAt(i + 1) == 'P' && sql.charAt(i + 2) == '.') {
                int j = i + 3;
                int s = j;
                while (j < n && isNameChar(sql.charAt(j))) {
                    j++;
                }
                if (j > s) {
                    String raw = paramStr(p, sql.substring(s, j));
                    validateRawWhere(raw);
                    sb.append(raw);
                    i = j;
                    continue;
                }
            }
            if (c == ':' && i + 1 < n && isNameStart(sql.charAt(i + 1))) {
                int j = i + 1;
                int s = j;
                while (j < n && isNameChar(sql.charAt(j))) {
                    j++;
                }
                sb.append('?');
                params.add(p.get(sql.substring(s, j)));
                i = j;
                continue;
            }
            sb.append(c);
            i++;
        }
        return new SqlFragment(sb.toString(), params);
    }

    private boolean isNameStart(char c) {
        return Character.isLetter(c) || c == '_';
    }

    private boolean isNameChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private SqlFragment buildWhereSql(ApiSpec spec, Map<String, Object> params) {
        // 自由文本 where（body 路径 where_sql）优先：校验后按平台模板写法渲染成 WHERE 片段
        if (spec.rawWhere != null && !spec.rawWhere.trim().isEmpty()) {
            validateRawWhere(spec.rawWhere);
            return renderRawWhere(spec.rawWhere, params);
        }
        if (spec.where != null) {
            return buildSqlFromTreeNode(spec.where, params);
        }
        if (spec.conditionRows != null && !spec.conditionRows.isEmpty()) {
            // SQLHEAD 行是查询前缀（SELECT...FROM...JOIN...），不参与 WHERE 构建
            List<Map<String, Object>> whereRows = new ArrayList<>();
            for (Map<String, Object> r : spec.conditionRows) {
                if (!isHeadConditionRow(r)) {
                    whereRows.add(r);
                }
            }
            if (!whereRows.isEmpty()) {
                return buildSqlFromFlatConditions(whereRows, params);
            }
        }
        return SqlFragment.EMPTY;
    }

    /** 是否为查询前缀行（operator=SQLHEAD / field_name=__SQL_HEAD__），该行承载 FROM/JOIN 片段而非筛选条件。 */
    private boolean isHeadConditionRow(Map<String, Object> row) {
        return "SQLHEAD".equals(str(row.get("operator")).toUpperCase())
                || "__SQL_HEAD__".equals(str(row.get("field_name")));
    }

    /** 是否为自由文本 WHERE 行（operator=RAW / field_name=__RAW_WHERE__）。 */
    private boolean isRawWhereRow(Map<String, Object> row) {
        return "RAW".equals(str(row.get("operator")).toUpperCase())
                || "__RAW_WHERE__".equals(str(row.get("field_name")));
    }

    /** 从扁平 bdst_api_condition 行重建树 → SQL。 */
    private SqlFragment buildSqlFromFlatConditions(List<Map<String, Object>> rows, Map<String, Object> overrideParams) {
        // 根节点：parent_id 为空 / null / '0'
        List<Map<String, Object>> roots = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            String parentId = str(r.get("parent_id"));
            if (parentId.isEmpty() || "0".equals(parentId)) {
                roots.add(r);
            }
        }
        if (roots.isEmpty()) {
            // 没有显式根，则全部按叶子顺序用 AND 连接
            return combineLeaves(rows, overrideParams, "AND");
        }
        StringBuilder sb = new StringBuilder();
        List<Object> allParams = new ArrayList<>();
        for (Map<String, Object> root : roots) {
            SqlFragment frag = buildSqlFromNode(root, rows, overrideParams);
            if (frag.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(" AND ");
            }
            sb.append(frag.sql);
            allParams.addAll(frag.params);
        }
        return sb.length() == 0 ? SqlFragment.EMPTY : new SqlFragment(sb.toString(), allParams);
    }

    /** 单个节点（NODE 或 LEAF）→ SQL。 */
    @SuppressWarnings("unchecked")
    private SqlFragment buildSqlFromNode(Map<String, Object> node, List<Map<String, Object>> allRows,
                                        Map<String, Object> overrideParams) {
        String kind = str(node.get("node_kind")).toUpperCase();
        if ("NODE".equals(kind) || node.get("conditions") instanceof List) {
            // 逻辑节点：找直接子节点
            List<Map<String, Object>> children = new ArrayList<>();
            String nodeId = str(node.get("condition_id"));
            for (Map<String, Object> r : allRows) {
                if (nodeId.equals(str(r.get("parent_id")))) {
                    children.add(r);
                }
            }
            if (children.isEmpty() && node.get("conditions") instanceof List) {
                // body 树节点：conditions 已是子节点列表
                children = (List<Map<String, Object>>) node.get("conditions");
            }
            if (children.isEmpty()) {
                return SqlFragment.EMPTY;
            }
            String logic = str(node.get("logic")).toUpperCase();
            if (logic.isEmpty()) {
                logic = "AND";
            }
            StringBuilder sb = new StringBuilder();
            List<Object> params = new ArrayList<>();
            for (Map<String, Object> child : children) {
                SqlFragment childFrag;
                if (child.get("conditions") instanceof List) {
                    childFrag = buildSqlFromTreeNode(child, overrideParams);
                } else {
                    childFrag = buildSqlFromNode(child, allRows, overrideParams);
                }
                if (childFrag.isEmpty()) {
                    continue;
                }
                if (sb.length() > 0) {
                    sb.append(" ").append(logic).append(" ");
                }
                sb.append(childFrag.sql);
                params.addAll(childFrag.params);
            }
            if (sb.length() == 0) {
                return SqlFragment.EMPTY;
            }
            return new SqlFragment("(" + sb + ")", params);
        }
        // 叶子节点
        return buildLeafSql(node, overrideParams);
    }

    /** 从 body 的树节点（Map）构造 SQL。 */
    @SuppressWarnings("unchecked")
    private SqlFragment buildSqlFromTreeNode(Map<String, Object> node, Map<String, Object> overrideParams) {
        if (node == null || node.isEmpty()) {
            return SqlFragment.EMPTY;
        }
        // 节点：含 conditions 列表
        if (node.get("conditions") instanceof List) {
            List<Map<String, Object>> children = (List<Map<String, Object>>) node.get("conditions");
            if (children.isEmpty()) {
                return SqlFragment.EMPTY;
            }
            String logic = str(node.get("logic")).toUpperCase();
            if (logic.isEmpty()) {
                logic = "AND";
            }
            StringBuilder sb = new StringBuilder();
            List<Object> params = new ArrayList<>();
            for (Map<String, Object> child : children) {
                SqlFragment childFrag = buildSqlFromTreeNode(child, overrideParams);
                if (childFrag.isEmpty()) {
                    continue;
                }
                if (sb.length() > 0) {
                    sb.append(" ").append(logic).append(" ");
                }
                sb.append(childFrag.sql);
                params.addAll(childFrag.params);
            }
            return sb.length() == 0 ? SqlFragment.EMPTY : new SqlFragment("(" + sb + ")", params);
        }
        // 叶子：含 field/op/value
        return buildLeafSql(node, overrideParams);
    }

    /** 叶子 → SQL。op 支持：=, !=, <>, >, <, >=, <=, LIKE, NOT LIKE, IN, NOT IN, BETWEEN, IS NULL, IS NOT NULL。 */
    private SqlFragment buildLeafSql(Map<String, Object> leaf, Map<String, Object> overrideParams) {
        // 自由文本 where 行（保存时 operator=RAW）：condition_value 即 where 片段，原样拼入，不做字段/占位符处理
        String rawOp = str(leaf.get("op")).toUpperCase();
        if (rawOp.isEmpty()) {
            rawOp = str(leaf.get("operator")).toUpperCase();
        }
        if ("RAW".equals(rawOp)) {
            Object rawValue = leaf.get("condition_value");
            if (rawValue == null) {
                rawValue = leaf.get("value");
            }
            if (rawValue == null || rawValue.toString().trim().isEmpty()) {
                return SqlFragment.EMPTY;
            }
            validateRawWhere(rawValue.toString());
            return renderRawWhere(rawValue.toString(), overrideParams);
        }
        String field = str(leaf.get("field"));
        if (field.isEmpty()) {
            field = str(leaf.get("field_name"));
        }
        if (field.isEmpty()) {
            return SqlFragment.EMPTY;
        }
        validateFieldName(field);
        String op = str(leaf.get("op")).toUpperCase();
        if (op.isEmpty()) {
            op = str(leaf.get("operator")).toUpperCase();
        }
        if (op.isEmpty()) {
            op = "=";
        }
        Object value = leaf.get("value");
        if (value == null) {
            value = leaf.get("condition_value");
        }
        // 调用方参数覆盖：按 field_name 同名 key
        if (overrideParams != null && overrideParams.containsKey(field)) {
            value = overrideParams.get(field);
        }

        // IS NULL / IS NOT NULL：无参数
        if ("IS NULL".equals(op) || "IS NOT NULL".equals(op)) {
            return new SqlFragment(field + " " + op, Collections.emptyList());
        }

        // IN / NOT IN：值按逗号拆分
        if ("IN".equals(op) || "NOT IN".equals(op)) {
            List<Object> items = splitCsv(value);
            if (items.isEmpty()) {
                return SqlFragment.EMPTY; // IN () 非法，直接跳过
            }
            StringBuilder placeholders = new StringBuilder();
            for (int i = 0; i < items.size(); i++) {
                if (i > 0) {
                    placeholders.append(",");
                }
                placeholders.append("?");
            }
            return new SqlFragment(field + " " + op + " (" + placeholders + ")", items);
        }

        // BETWEEN：值形如 "a ~ b" 或 "a,b"
        if ("BETWEEN".equals(op)) {
            List<Object> range = splitRange(value);
            if (range.size() != 2) {
                return SqlFragment.EMPTY;
            }
            return new SqlFragment(field + " BETWEEN ? AND ?", range);
        }

        // LIKE / NOT LIKE：直接占位，% 由调用方在值里写
        if ("LIKE".equals(op) || "NOT LIKE".equals(op)) {
            return new SqlFragment(field + " " + op + " ?", Collections.singletonList(value));
        }

        // 通用比较：=, !=, <>, >, <, >=, <=
        return new SqlFragment(field + " " + op + " ?", Collections.singletonList(value));
    }

    /** 仅当 bdst_api_condition 没有显式根节点时使用：所有行按叶子顺序以 AND 连接。 */
    private SqlFragment combineLeaves(List<Map<String, Object>> rows, Map<String, Object> overrideParams, String logic) {
        StringBuilder sb = new StringBuilder();
        List<Object> params = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            SqlFragment frag = buildLeafSql(row, overrideParams);
            if (frag.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(" ").append(logic).append(" ");
            }
            sb.append(frag.sql);
            params.addAll(frag.params);
        }
        return sb.length() == 0 ? SqlFragment.EMPTY : new SqlFragment("(" + sb + ")", params);
    }

    // ============================ SELECT / COUNT 构造 ============================

    /** 查询前缀（SELECT...FROM...[JOIN...]）模板里 FROM 的定位（取第一个 FROM，SELECT 列表内不允许出现该词） */
    private static final Pattern HEAD_FROM_PATTERN = Pattern.compile("\\bfrom\\b", Pattern.CASE_INSENSITIVE);

    /**
     * 校验查询前缀：必须是单条 SELECT...FROM...[JOIN...] 语句（不含 WHERE）；
     * 禁止改变语态的关键字、语句分隔符、注释符，不支持模板指令与命名参数（参数只能出现在 WHERE 中）。
     */
    private void validateQueryHead(String head) {
        String t = head == null ? "" : head.trim();
        if (t.isEmpty()) {
            return;
        }
        if (!Pattern.compile("^select\\b", Pattern.CASE_INSENSITIVE).matcher(t).find()) {
            throw new RuntimeException("查询语句必须以 SELECT 开头");
        }
        if (!HEAD_FROM_PATTERN.matcher(t).find()) {
            throw new RuntimeException("查询语句缺少 FROM 子句");
        }
        if (Pattern.compile("\\bwhere\\b", Pattern.CASE_INSENSITIVE).matcher(t).find()) {
            throw new RuntimeException("WHERE 条件请填写在筛选条件区域，查询前缀中不要包含 WHERE");
        }
        for (String sym : FORBIDDEN_SQL_SYMBOLS) {
            if (t.contains(sym)) {
                throw new RuntimeException("查询语句不允许包含符号：" + sym);
            }
        }
        if (t.indexOf(':') >= 0) {
            throw new RuntimeException("查询前缀不支持 :参数，命名参数只能用于筛选条件");
        }
        if (t.indexOf('#') >= 0 || t.indexOf('&') >= 0) {
            throw new RuntimeException("查询前缀不支持模板指令（#if / &P 等），只能用于筛选条件");
        }
        java.util.regex.Matcher m = FORBIDDEN_SQL_KEYWORDS.matcher(t);
        if (m.find()) {
            throw new RuntimeException("查询语句不允许包含改变 SQL 语态的关键字：" + m.group(0));
        }
    }

    /** 按点分段校验并加标识符引号（支持 别名.列名 / 模式.表.列，避免 "a.b" 被整体引号包裹）。 */
    private static final Pattern IDENTIFIER_SEGMENT_PATTERN =
            Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");

    private String quoteQualifiedField(String field, DatabaseType dbType) {
        validateFieldName(field);
        String[] segments = field.split("\\.");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < segments.length; i++) {
            if (!IDENTIFIER_SEGMENT_PATTERN.matcher(segments[i]).matches()) {
                throw new RuntimeException("字段名包含非法标识符：" + field);
            }
            if (i > 0) {
                sb.append(".");
            }
            sb.append(DatabaseDialect.quoteIdentifier(segments[i], dbType));
        }
        return sb.toString();
    }

    /** 构造 SELECT 语句（带 WHERE；按需追加分页）。有查询前缀（联表）时以前缀为准，否则按单表自动拼装。 */
    private String buildSelectSql(ApiSpec spec, SqlFragment whereSql, DatabaseType dbType, boolean paginate) {
        StringBuilder sql = new StringBuilder();
        String head = spec.queryHead == null ? "" : spec.queryHead.trim();
        if (!head.isEmpty()) {
            // 联表/自定义前缀模式：SELECT...FROM...[JOIN...] 由前端整段维护
            validateQueryHead(head);
            sql.append(head);
        } else {
            String fieldsPart;
            if (spec.fields == null || spec.fields.isEmpty()) {
                fieldsPart = "*";
            } else {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < spec.fields.size(); i++) {
                    String f = spec.fields.get(i);
                    if (i > 0) {
                        sb.append(", ");
                    }
                    sb.append(quoteQualifiedField(f, dbType));
                }
                fieldsPart = sb.toString();
            }
            sql.append("SELECT ").append(fieldsPart)
                    .append(" FROM ").append(DatabaseDialect.quoteIdentifier(spec.tableCode, dbType));
        }
        if (!whereSql.isEmpty()) {
            sql.append(" WHERE ").append(whereSql.sql);
        }
        if (paginate) {
            sql.append(" ").append(paginationClause(dbType));
        }
        return sql.toString();
    }

    /** 构造 COUNT 语句（与 SELECT 同 WHERE，不含分页）。有查询前缀时以前缀的 FROM/JOIN 部分为准。 */
    private String buildCountSql(ApiSpec spec, SqlFragment whereSql) {
        StringBuilder sql = new StringBuilder();
        String head = spec.queryHead == null ? "" : spec.queryHead.trim();
        if (!head.isEmpty()) {
            validateQueryHead(head);
            java.util.regex.Matcher fm = HEAD_FROM_PATTERN.matcher(head);
            if (!fm.find()) {
                throw new RuntimeException("查询语句缺少 FROM 子句");
            }
            sql.append("SELECT COUNT(*) ").append(head.substring(fm.start()));
        } else {
            sql.append("SELECT COUNT(*) FROM ").append(spec.tableCode);
        }
        if (!whereSql.isEmpty()) {
            sql.append(" WHERE ").append(whereSql.sql);
        }
        return sql.toString();
    }

    /** 各库分页子句：MySQL/PG/Kingbase/SQLite/DM8 用 LIMIT/OFFSET；Oracle/SQLServer/DB2 用 OFFSET/FETCH。 */
    private String paginationClause(DatabaseType dbType) {
        if (dbType == DatabaseType.ORACLE
                || dbType == DatabaseType.SQLSERVER
                || dbType == DatabaseType.DB2) {
            return "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
        }
        return "LIMIT ? OFFSET ?";
    }

    /** 按目标库方言把分页参数追加到 params（顺序与 {@link #paginationClause} 的占位符一致）。 */
    private void applyPaginationParams(List<Object> params, DatabaseType dbType, int pageNo, int pageSize) {
        if (dbType == DatabaseType.ORACLE
                || dbType == DatabaseType.SQLSERVER
                || dbType == DatabaseType.DB2) {
            // OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
            params.add((pageNo - 1) * pageSize);
            params.add(pageSize);
        } else {
            // LIMIT ? OFFSET ?
            params.add(pageSize);
            params.add((pageNo - 1) * pageSize);
        }
    }

    // ============================ bdst_api_task 写入（SaveDataComponent dataId） ============================

    /** 插入 running 任务行（通过 ApiInterface.insertApiTask dataId）。 */
    private void insertTask(String taskId, String apiId, String state, String requestParamJson,
                            Timestamp startTime, String userId) {
        Timestamp creation = new Timestamp(System.currentTimeMillis());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("task_id", taskId);
        data.put("api_id", apiId);
        data.put("task_state", state);
        data.put("request_param", requestParamJson);
        data.put("start_time", startTime);
        data.put("created_user_id", userId);
        data.put("creation_date", creation);
        Map<String, Object> param = new LinkedHashMap<>();
        param.put("dataId", "ApiInterface.insertApiTask");
        param.put("data", data);
        try {
            saveData.run(param);
            logger.info("写入 bdst_api_task：task_id={}, api_id={}, state={}", taskId, apiId, state);
        } catch (Exception e) {
            logger.error("写入 bdst_api_task 失败：task_id={}, api_id={}", taskId, apiId, e);
            throw new RuntimeException("写入任务记录失败：" + e.getMessage(), e);
        }
    }

    /** 更新任务为 success（通过 ApiInterface.updateApiTaskSuccess dataId）。 */
    private void updateTaskSuccess(String taskId, long rowCount, Timestamp endTime) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("task_id", taskId);
        data.put("row_count", rowCount);
        data.put("end_time", endTime);
        Map<String, Object> param = new LinkedHashMap<>();
        param.put("dataId", "ApiInterface.updateApiTaskSuccess");
        param.put("data", data);
        try {
            saveData.run(param);
        } catch (Exception e) {
            logger.error("更新 bdst_api_task 为 success 失败：task_id={}", taskId, e);
        }
    }

    /** 更新任务为 failed（通过 ApiInterface.updateApiTaskFailed dataId）。 */
    private void updateTaskFailed(String taskId, String errorMsg, Timestamp endTime) {
        // 错误信息截断，避免超长
        String msg = errorMsg == null ? "" : errorMsg;
        if (msg.length() > 1000) {
            msg = msg.substring(0, 1000);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("task_id", taskId);
        data.put("error_msg", msg);
        data.put("end_time", endTime);
        Map<String, Object> param = new LinkedHashMap<>();
        param.put("dataId", "ApiInterface.updateApiTaskFailed");
        param.put("data", data);
        try {
            saveData.run(param);
        } catch (Exception e) {
            logger.error("更新 bdst_api_task 为 failed 失败：task_id={}", taskId, e);
        }
    }

    /** 在已抛异常的 catch 块中调用：吞掉写入失败，避免覆盖原始异常。 */
    private void safeUpdateTaskFailed(String taskId, String errorMsg) {
        try {
            updateTaskFailed(taskId, errorMsg, new Timestamp(System.currentTimeMillis()));
        } catch (Exception ignore) {
            // 任务回写失败不应影响主流程的异常返回
        }
    }

    // ============================ IP 白名单 ============================

    /** 加载 bdst_api_ip 中 api_id 对应的白名单（按已有 dataId）。 */
    private List<String> loadIpWhitelist(String apiId) {
        Map<String, Object> param = new LinkedHashMap<>();
        param.put("dataId", "ApiInterface.selectIpsByApiId");
        param.put("api_id", apiId);
        List<Map<String, Object>> rows = queryList(param);
        List<String> ips = new ArrayList<>();
        if (rows != null) {
            for (Map<String, Object> r : rows) {
                String ip = str(r.get("ip_value")).trim();
                if (!ip.isEmpty()) {
                    ips.add(ip);
                }
            }
        }
        return ips;
    }

    /**
     * 判断 clientIp 是否匹配 entry（精确 IPv4 或 CIDR，如 192.168.1.0/24）。
     * 仅支持 IPv4；非 CIDR 时按精确匹配。
     */
    private boolean ipMatches(String clientIp, String entry) {
        if (clientIp == null || clientIp.isEmpty() || entry == null || entry.isEmpty()) {
            return false;
        }
        // 处理 X-Forwarded-For 可能含多 IP 的情况，取首个
        String ip = clientIp.split(",")[0].trim();
        String rule = entry.trim();
        if (!rule.contains("/")) {
            return ip.equals(rule);
        }
        // CIDR
        try {
            int slash = rule.indexOf('/');
            String baseStr = rule.substring(0, slash);
            int prefix = Integer.parseInt(rule.substring(slash + 1));
            long ipLong = ipv4ToLong(ip);
            long baseLong = ipv4ToLong(baseStr);
            if (ipLong < 0 || baseLong < 0 || prefix < 0 || prefix > 32) {
                return false;
            }
            long mask = prefix == 0 ? 0L : (0xFFFFFFFFL << (32 - prefix)) & 0xFFFFFFFFL;
            return (ipLong & mask) == (baseLong & mask);
        } catch (Exception e) {
            logger.warn("CIDR 匹配异常：client={}, entry={}, err={}", clientIp, entry, e.getMessage());
            return false;
        }
    }

    /** IPv4 → 32-bit 无符号 long；非法返回 -1。 */
    private long ipv4ToLong(String ip) {
        String[] parts = ip.split("\\.");
        if (parts.length != 4) {
            return -1;
        }
        long result = 0L;
        for (String p : parts) {
            int octet = Integer.parseInt(p);
            if (octet < 0 || octet > 255) {
                return -1;
            }
            result = (result << 8) | octet;
        }
        return result & 0xFFFFFFFFL;
    }

    // ============================ 工具 ============================

    /** 通过 IDataPort 执行 SELECT 查询，返回 List<Map>。 */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> queryList(Map<String, Object> param) {
        Object result = queryDataForList.run(param);
        if (result instanceof List) {
            return (List<Map<String, Object>>) result;
        }
        return Collections.emptyList();
    }

    /**
     * 解析调用方 IP：从当前 Spring MVC 请求线程上下文取 HttpServletRequest，
     * 优先 X-Forwarded-For 首个，回退 getRemoteAddr。
     * 构件不直接注入 HttpServletRequest（与项目内其他构件一致），通过 RequestContextHolder 取。
     */
    private String resolveClientIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) {
                return "";
            }
            HttpServletRequest request = attrs.getRequest();
            String xff = request.getHeader("X-Forwarded-For");
            if (xff != null && !xff.trim().isEmpty()) {
                return xff.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        } catch (Exception e) {
            logger.warn("取调用方 IP 失败：{}", e.getMessage());
            return "";
        }
    }

    /** 当前登录用户 ID（无登录态返回空串，与 DatabaseStructuredGatherDataComponent 一致） */
    private String currentUserId() {
        try {
            return com.sunsheen.hearken.dev.api.context.ServiceContexts
                    .getSystemAdapter().getCurrentUser().getAccount();
        } catch (Exception e) {
            return "";
        }
    }

    /** 测试模式是否异步。 */
    private boolean isAsyncSpec(ApiSpec spec) {
        return ASYNC_FLAG_ASYNC.equals(spec.asyncFlag);
    }

    /** 生成不带短横线的 UUID 作为主键。 */
    private String newTaskId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /** 字段名安全校验：防止 SQL 注入（结合 DatabaseDialect.quoteIdentifier 双重保护）。 */
    private void validateFieldName(String field) {
        if (field == null || field.isEmpty()) {
            throw new RuntimeException("字段名不能为空");
        }
        if (!FIELD_NAME_PATTERN.matcher(field).matches()) {
            throw new RuntimeException("字段名包含非法字符：" + field);
        }
    }

    /** 按逗号拆分值（用于 IN/NOT IN）。 */
    private List<Object> splitCsv(Object value) {
        if (value == null) {
            return Collections.emptyList();
        }
        String s = value.toString();
        if (s.isEmpty()) {
            return Collections.emptyList();
        }
        // 支持值本身是 List
        if (value instanceof List) {
            return new ArrayList<>((List<?>) value);
        }
        String[] parts = s.split(",");
        List<Object> result = new ArrayList<>(parts.length);
        for (String p : parts) {
            String v = p.trim();
            if (!v.isEmpty()) {
                result.add(v);
            }
        }
        return result;
    }

    /** 按分隔符拆分 BETWEEN 的两个端点（"a ~ b" 或 "a,b"）。 */
    private List<Object> splitRange(Object value) {
        if (value == null) {
            return Collections.emptyList();
        }
        String s = value.toString().trim();
        if (s.isEmpty()) {
            return Collections.emptyList();
        }
        String[] parts;
        if (s.contains("~")) {
            parts = s.split("~", 2);
        } else if (s.contains(",")) {
            parts = s.split(",", 2);
        } else {
            // 单值 BETWEEN 不合法
            return Collections.emptyList();
        }
        List<Object> result = new ArrayList<>(2);
        result.add(parts[0].trim());
        result.add(parts[1].trim());
        return result;
    }

    /** 安全的 toString。 */
    private static String str(Object o) {
        return o == null ? "" : o.toString();
    }

    // ============================ 内部模型 ============================

    /** API 规范（来自 api_id 或 body）。 */
    private static class ApiSpec {
        String apiId = "";
        String apiName = "";
        String dataLayer = "";
        String tableCode = "";
        String outputFormat = "";
        String contentType = "";
        String asyncFlag = "";
        String pageFlag = "";
        String publishState = "";
        List<String> fields = Collections.emptyList();
        List<Map<String, Object>> conditionRows = Collections.emptyList();
        Map<String, Object> where;
        /** 自由文本 WHERE 片段（body 路径 where_sql） */
        String rawWhere = "";
        /** 查询前缀 SELECT...FROM...[JOIN...]（不含 WHERE），为空时按 table+fields 自动拼装 */
        String queryHead = "";
        Boolean async;
        Integer pageNo;
        Integer pageSize;
        String targetConnectId = "";
    }
}
