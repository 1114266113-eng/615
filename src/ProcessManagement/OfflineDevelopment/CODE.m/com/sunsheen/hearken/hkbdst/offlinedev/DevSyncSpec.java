package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

/**
 * 数据同步节点的规格（{@code bdst_dev_task.node_type = sync} 的脚本内容）。
 *
 * <p>这类节点<b>不写脚本</b>：页面上用「数据同步配置」弹窗填写「源库连接 + 源表 → 目标库连接 + 目标表
 * + 字段映射」，保存时编译成 JSON 规格写进 {@code bdst_dev_task.code_content}，
 * 由 {@code SyncNodeExecutor} 读取执行（执行器口径不变）。
 *
 * <p>本类负责<b>落库前的校验与归一化</b>：把弹窗 / 手工写的规格统一成
 * {@code source / target / columnMapping / concurrency} 四段的规范形态，缺字段、表名字段名不合法、
 * 写入方式不可识别都在保存时就报错，而不是等运行到一半才发现。校验口径与执行器保持一致：
 * <ul>
 *   <li>表名 / 字段名白名单 {@code [A-Za-z_][A-Za-z0-9_$.]*}（防注入，同 {@code SyncNodeExecutor}）；</li>
 *   <li>源库 / 目标库连接都必须显式给出：只给目标库时执行器会把节点级 {@code target_connect_id}
 *       回落到源库，容易「从目标库读、再写回目标库」，所以这里直接要求两个连接都填；
 *       {@code source.type=upstream}（源是上游节点输出）除外——源库/源表在运行期按上游输出确定；</li>
 *   <li>字段映射取 {@code columnMapping}；没写时按 {@code source.columns} / {@code target.columns}
 *       位置对齐（与执行器一致），两列数量不一致则报错；</li>
 *   <li>{@code writeMode} 只认 {@code append} / {@code overwrite}，默认 {@code append}；
 *       {@code concurrency} 取正整数，默认 1（本期执行器按单线程搬运）。</li>
 * </ul>
 */
public final class DevSyncSpec {

    /** 表名 / 字段名安全校验：只允许字母数字下划线、点（schema.table），与执行器同一口径 */
    private static final Pattern IDENTIFIER = Pattern.compile("^[A-Za-z_][A-Za-z0-9_$.]*$");

    /** 归一化后的规格（落库 / 执行器读取都用它） */
    private final JSONObject spec;
    private final String sourceConnectId;
    private final String sourceTable;
    private final String targetConnectId;
    private final String targetTable;
    private final String writeMode;
    private final int columns;

    private DevSyncSpec(JSONObject spec, String sourceConnectId, String sourceTable, String targetConnectId,
                        String targetTable, String writeMode, int columns) {
        this.spec = spec;
        this.sourceConnectId = sourceConnectId;
        this.sourceTable = sourceTable;
        this.targetConnectId = targetConnectId;
        this.targetTable = targetTable;
        this.writeMode = writeMode;
        this.columns = columns;
    }

    /**
     * 解析并校验同步规格。
     *
     * @param content 弹窗保存的 JSON 规格
     * @throws RuntimeException 内容不是 JSON 对象、缺源 / 目标、表名或字段名不合法、写入方式不可识别
     */
    public static DevSyncSpec parse(String content) {
        String text = DevValues.str(content);
        if (text.isEmpty()) {
            throw new RuntimeException("数据同步节点必须配置同步规格（源库 → 目标库 + 字段映射），不能保存空内容");
        }
        JSONObject spec;
        try {
            spec = JSONUtil.parseObj(text);
        } catch (RuntimeException e) {
            throw new RuntimeException("数据同步节点的内容必须是 JSON 规格（source / target / columnMapping），解析失败：" + e.getMessage());
        }
        if (spec == null || spec.isEmpty()) {
            throw new RuntimeException("数据同步节点的内容必须是 JSON 规格（source / target / columnMapping）");
        }

        JSONObject source = spec.getJSONObject("source");
        JSONObject target = spec.getJSONObject("target");
        if (source == null || target == null) {
            throw new RuntimeException("同步规格缺少 source / target，无法确定源表与目标表");
        }

        String sourceConnectId = DevValues.str(source.getStr("connect_id"));
        String targetConnectId = DevValues.str(target.getStr("connect_id"));
        // 源可以是「另一张表」，也可以是「上游节点的输出」（source.type=upstream）：
        // 后者在运行期才按上游输出确定源库/源表，保存期只需校验上游节点标识
        boolean upstreamSource = isUpstreamSource(source);
        String sourceTable;
        if (upstreamSource) {
            sourceTable = DevValues.str(source.getStr("table"));
            String upstream = DevValues.firstNonEmpty(DevValues.str(source.getStr("node")),
                    DevValues.str(source.getStr("upstream")));
            if (upstream.isEmpty()) {
                throw new RuntimeException("source.type=upstream 时必须指定上游节点（source.node，填节点别名或节点ID）");
            }
            // 别名与数字节点ID 都允许，只做字符集校验（与 ${up.<别名>...} 的表达式口径一致）
            if (!upstream.matches("[A-Za-z0-9_]{1,64}")) {
                throw new RuntimeException("上游节点标识不合法：" + upstream + "（只允许字母/数字/下划线，填节点别名或节点ID）");
            }
        } else {
            if (sourceConnectId.isEmpty()) {
                throw new RuntimeException("同步规格必须指定源库连接（source.connect_id）");
            }
            sourceTable = requireIdentifier(source.getStr("table"), "源表名（source.table）");
        }
        if (targetConnectId.isEmpty()) {
            throw new RuntimeException("同步规格必须指定目标库连接（target.connect_id）——数据同步就是要把数据写到这个库");
        }
        String targetTable = requireIdentifier(target.getStr("table"), "目标表名（target.table）");

        String writeMode = DevValues.str(target.getStr("writeMode")).toLowerCase(Locale.ROOT);
        if (writeMode.isEmpty()) {
            writeMode = DevNodeConstants.SYNC_WRITE_APPEND;
        }
        if (!DevNodeConstants.SYNC_WRITE_APPEND.equals(writeMode)
                && !DevNodeConstants.SYNC_WRITE_OVERWRITE.equals(writeMode)) {
            throw new RuntimeException("写入方式不合法：" + writeMode + "，仅支持 append / overwrite");
        }

        List<Map<String, String>> mappings = readMappings(spec, source, target);

        // 归一化：补默认值、统一大小写、保证 columnMapping 一定存在（执行器据此统一走映射分支）；
        // 用有序 JSONObject，保证落库后的 JSON 字段顺序稳定，页面「查看脚本」读起来一致
        JSONObject normalized = new JSONObject(true);
        normalized.set("source", normalizedEndpoint(source, sourceConnectId, sourceTable, mappings, true));
        normalized.set("target", normalizedEndpoint(target, targetConnectId, targetTable, mappings, false));
        JSONArray mapping = new JSONArray();
        for (Map<String, String> item : mappings) {
            JSONObject row = new JSONObject(true);
            row.set("source", item.get("source"));
            row.set("target", item.get("target"));
            mapping.add(row);
        }
        normalized.set("columnMapping", mapping);
        normalized.set("concurrency", requireConcurrency(spec.get("concurrency")));
        return new DevSyncSpec(normalized, sourceConnectId, sourceTable, targetConnectId, targetTable, writeMode,
                mappings.size());
    }

    /** 归一化后的规格 JSON（缩进格式，便于在「查看脚本」里直接阅读） */
    public String toJson() {
        return JSONUtil.toJsonPrettyStr(spec);
    }

    public String getSourceConnectId() {
        return sourceConnectId;
    }

    public String getSourceTable() {
        return sourceTable;
    }

    /** 目标库连接：保存时同步写回节点级 {@code target_connect_id}（审核快照 / 监控页展示用） */
    public String getTargetConnectId() {
        return targetConnectId;
    }

    public String getTargetTable() {
        return targetTable;
    }

    public String getWriteMode() {
        return writeMode;
    }

    /** 字段映射数量 */
    public int getColumns() {
        return columns;
    }

    /** 端点归一化：保留规格里的抽取条件（where / partition），显式补齐 connect_id / table / columns */
    private static JSONObject normalizedEndpoint(JSONObject raw, String connectId, String table,
                                                 List<Map<String, String>> mappings, boolean sourceSide) {
        JSONObject endpoint = new JSONObject(true);
        if (sourceSide && isUpstreamSource(raw)) {
            // 上游源：运行期按上游输出决定源库/源表，这里必须保留 type / node（否则执行器会当普通表搬运）
            endpoint.set("type", "upstream");
            String upstream = DevValues.firstNonEmpty(DevValues.str(raw.getStr("node")),
                    DevValues.str(raw.getStr("upstream")));
            endpoint.set("node", upstream);
            String output = DevValues.str(raw.getStr("output"));
            if (!output.isEmpty()) {
                endpoint.set("output", output);
            }
            if (!table.isEmpty()) {
                endpoint.set("table", table);
            }
        } else {
            endpoint.set("connect_id", connectId);
            endpoint.set("table", table);
        }
        String where = DevValues.str(raw.getStr("where"));
        if (where.isEmpty()) {
            where = DevValues.str(raw.getStr("partition"));
        }
        if (!where.isEmpty()) {
            endpoint.set("where", where);
        }
        JSONArray columns = new JSONArray();
        for (Map<String, String> mapping : mappings) {
            columns.add(sourceSide ? mapping.get("source") : mapping.get("target"));
        }
        endpoint.set("columns", columns);
        return endpoint;
    }

    /** 字段映射：优先 columnMapping，其次 source.columns / target.columns 位置对齐 */
    private static List<Map<String, String>> readMappings(JSONObject spec, JSONObject source, JSONObject target) {
        List<Map<String, String>> mappings = new ArrayList<>();
        JSONArray columnMapping = spec.getJSONArray("columnMapping");
        if (columnMapping != null && !columnMapping.isEmpty()) {
            for (Object element : columnMapping) {
                JSONObject item = element instanceof JSONObject ? (JSONObject) element : null;
                if (item == null) {
                    throw new RuntimeException("columnMapping 的每一项必须是对象：{source, target}");
                }
                addMapping(mappings, item.getStr("source"), item.getStr("target"));
            }
            if (mappings.isEmpty()) {
                throw new RuntimeException("columnMapping 里没有有效的字段映射");
            }
            return mappings;
        }
        List<String> sourceColumns = columnList(source);
        List<String> targetColumns = columnList(target);
        if (sourceColumns.isEmpty()) {
            throw new RuntimeException("同步规格缺少字段映射：请填写 columnMapping，或给出 source.columns");
        }
        if (targetColumns.isEmpty()) {
            targetColumns = sourceColumns;
        }
        if (sourceColumns.size() != targetColumns.size()) {
            throw new RuntimeException("source.columns 与 target.columns 数量不一致（"
                    + sourceColumns.size() + " / " + targetColumns.size() + "）");
        }
        for (int i = 0; i < sourceColumns.size(); i++) {
            addMapping(mappings, sourceColumns.get(i), targetColumns.get(i));
        }
        return mappings;
    }

    private static void addMapping(List<Map<String, String>> mappings, String sourceColumn, String targetColumn) {
        String from = DevValues.str(sourceColumn);
        String to = DevValues.str(targetColumn);
        if (from.isEmpty()) {
            throw new RuntimeException("字段映射里存在未填写源字段的行");
        }
        if (to.isEmpty()) {
            to = from;
        }
        requireIdentifier(from, "源字段名");
        requireIdentifier(to, "目标字段名");
        Map<String, String> row = new LinkedHashMap<>();
        row.put("source", from);
        row.put("target", to);
        mappings.add(row);
    }

    private static List<String> columnList(JSONObject owner) {
        List<String> columns = new ArrayList<>();
        JSONArray array = owner.getJSONArray("columns");
        if (array == null) {
            return columns;
        }
        for (Object element : array) {
            String column = DevValues.str(element);
            if (!column.isEmpty()) {
                columns.add(column);
            }
        }
        return columns;
    }

    private static int requireConcurrency(Object value) {
        Integer concurrency = DevValues.intOrNull(value);
        if (concurrency == null) {
            return 1;
        }
        if (concurrency < 1) {
            throw new RuntimeException("并发度必须大于 0：" + concurrency);
        }
        return concurrency;
    }

    /** 源类型是否为「上游节点输出」 */
    private static boolean isUpstreamSource(JSONObject source) {
        return source != null && "upstream".equalsIgnoreCase(DevValues.str(source.getStr("type")));
    }

    private static String requireIdentifier(String value, String label) {
        String text = DevValues.str(value);
        if (text.isEmpty()) {
            throw new RuntimeException(label + "必填（格式：schema.table 或字段名）");
        }
        if (!IDENTIFIER.matcher(text).matches()) {
            throw new RuntimeException(label + "不合法：" + text + "（只允许字母/数字/下划线/点）");
        }
        return text;
    }
}
