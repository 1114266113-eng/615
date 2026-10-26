package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.sunsheen.hearken.hkbdst.offlinedev.DevNodeConstants;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

/**
 * 输出 schema 契约（设计三期 §10）：节点声明「我产出哪些列、是什么类型」，保存期校验格式，运行期校验真实结果。
 *
 * <p>存储形态（{@code bdst_dev_task.output_schema}，TEXT）：
 * <pre>
 * [{"name":"id","type":"BIGINT"},{"name":"amount","type":"DECIMAL"}]
 * </pre>
 * 也接受 {@code ["id:BIGINT","amount:DECIMAL"]} 或 {@code ["id","amount"]}（不声明类型）。
 *
 * <p>类型比较按「族」而非具体方言名：{@code VARCHAR2} 与 {@code STRING} 同属字符族，
 * {@code NUMBER} 与 {@code DECIMAL} 同属数值族。这样同一份契约可以跑在达梦 / MySQL / Hive 上。
 */
public final class DevOutputSchema {

    private DevOutputSchema() {
    }

    /** 声明的列 */
    public static final class Spec {
        private final String name;
        private final String type;

        public Spec(String name, String type) {
            this.name = name;
            this.type = type == null ? "" : type.trim();
        }

        public String getName() {
            return name;
        }

        public String getType() {
            return type;
        }
    }

    /**
     * 解析并校验声明文本；空文本返回空列表（表示没有声明契约，不做校验）。
     *
     * @throws RuntimeException 不是 JSON、缺列名、列名不合法、列名重复
     */
    public static List<Spec> parse(String json) {
        List<Spec> specs = new ArrayList<>();
        String text = json == null ? "" : json.trim();
        if (text.isEmpty()) {
            return specs;
        }
        JSONArray array;
        try {
            array = JSONUtil.parseArray(text);
        } catch (RuntimeException e) {
            throw new RuntimeException("输出 schema 必须是 JSON 数组，例如 [{\"name\":\"id\",\"type\":\"BIGINT\"}]："
                    + e.getMessage());
        }
        Set<String> names = new LinkedHashSet<>();
        for (Object element : array) {
            String name;
            String type = "";
            if (element instanceof JSONObject) {
                JSONObject obj = (JSONObject) element;
                name = obj.getStr("name");
                type = obj.getStr("type");
            } else {
                String item = element == null ? "" : String.valueOf(element).trim();
                int colon = item.indexOf(':');
                if (colon > 0) {
                    name = item.substring(0, colon).trim();
                    type = item.substring(colon + 1).trim();
                } else {
                    name = item;
                }
            }
            if (name == null || name.trim().isEmpty()) {
                throw new RuntimeException("输出 schema 里存在未填写列名的一行");
            }
            String clean = name.trim();
            DevReferenceParser.validateIdentifier(clean);
            if (!names.add(clean.toLowerCase(Locale.ROOT))) {
                throw new RuntimeException("输出 schema 列名重复：" + clean);
            }
            specs.add(new Spec(clean, type));
        }
        return specs;
    }

    /** 规范化后的 JSON（保存时统一落库格式） */
    public static String toJson(List<Spec> specs) {
        JSONArray array = new JSONArray();
        for (Spec spec : specs) {
            JSONObject row = new JSONObject(true);
            row.set("name", spec.getName());
            if (!spec.getType().isEmpty()) {
                row.set("type", spec.getType());
            }
            array.add(row);
        }
        return array.toString();
    }

    /**
     * 运行期校验：真实结果集列必须与声明完全一致（名称忽略大小写，类型按族比较）。
     *
     * @throws SchemaMismatchException 不一致（错误码 {@link DevNodeConstants#ERR_OUTPUT_SCHEMA}）
     */
    public static void validate(String declaredJson, List<DevStagingTables.ColumnMeta> columns, String outputName) {
        List<Spec> specs = parse(declaredJson);
        if (specs.isEmpty()) {
            return;
        }
        List<DevStagingTables.ColumnMeta> actual = columns == null ? new ArrayList<>() : columns;
        String label = outputName == null || outputName.isEmpty() ? DevNodeConstants.DEFAULT_OUTPUT_NAME : outputName;
        Map<String, DevStagingTables.ColumnMeta> actualByName = new LinkedHashMap<>();
        for (DevStagingTables.ColumnMeta col : actual) {
            actualByName.put(col.getName().toLowerCase(Locale.ROOT), col);
        }
        List<String> problems = new ArrayList<>();
        for (Spec spec : specs) {
            DevStagingTables.ColumnMeta col = actualByName.remove(spec.getName().toLowerCase(Locale.ROOT));
            if (col == null) {
                problems.add("缺少列 " + spec.getName());
                continue;
            }
            if (!spec.getType().isEmpty()) {
                String expected = family(spec.getType());
                String real = family(col.getType());
                if (!expected.isEmpty() && !real.isEmpty() && !expected.equals(real)) {
                    problems.add("列 " + spec.getName() + " 类型不符（声明 " + spec.getType()
                            + "，实际 " + col.getType() + "）");
                }
            }
        }
        if (!actualByName.isEmpty()) {
            problems.add("多出未声明的列：" + String.join(", ", actualByName.keySet()));
        }
        if (!problems.isEmpty()) {
            throw new SchemaMismatchException("输出[" + label + "]与声明的 output_schema 不一致："
                    + String.join("；", problems));
        }
    }

    /** 类型族：数值 / 字符 / 时间 / 布尔 / 二进制 / 其它 */
    public static String family(String typeName) {
        String text = typeName == null ? "" : typeName.trim().toUpperCase(Locale.ROOT);
        if (text.isEmpty()) {
            return "";
        }
        int paren = text.indexOf('(');
        if (paren > 0) {
            text = text.substring(0, paren).trim();
        }
        if (text.matches(".*\\b(INT|INTEGER|BIGINT|SMALLINT|TINYINT|MEDIUMINT|LONG|NUMBER|NUMERIC|DECIMAL|DOUBLE|FLOAT|REAL|MONEY)\\b.*")) {
            return "numeric";
        }
        if (text.matches(".*\\b(CHAR|VARCHAR|VARCHAR2|NVARCHAR|NVARCHAR2|STRING|TEXT|LONGTEXT|MEDIUMTEXT|CLOB|NCHAR)\\b.*")) {
            return "string";
        }
        if (text.matches(".*\\b(DATE|DATETIME|TIMESTAMP|TIME|YEAR)\\b.*")) {
            return "datetime";
        }
        if (text.matches(".*\\b(BOOL|BOOLEAN|BIT)\\b.*")) {
            return "boolean";
        }
        if (text.matches(".*\\b(BLOB|BINARY|VARBINARY|BYTES|IMAGE|RAW)\\b.*")) {
            return "binary";
        }
        return "other";
    }

    /** schema 不一致（运行期按 OUTPUT_SCHEMA 失败） */
    public static final class SchemaMismatchException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public SchemaMismatchException(String message) {
            super(message);
        }
    }
}
