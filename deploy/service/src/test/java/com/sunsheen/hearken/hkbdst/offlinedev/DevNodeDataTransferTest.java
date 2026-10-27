package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevFlowDag;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevNodeOutput;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevReferenceParser;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevStagingTables;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevStagingTables.ColumnMeta;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

/**
 * 节点数据传递（Phase 1 最小闭环）单元测试：
 * 验证别名规则、表达式解析、转义、临时物化表名、DAG 隐式依赖与拓扑防环、以及引用占位符安全替换。
 */
public class DevNodeDataTransferTest {

    @Test
    public void testAliasValidation() {
        // 合法别名
        Assertions.assertDoesNotThrow(() -> DevReferenceParser.validateAlias("extract_ods"));
        Assertions.assertDoesNotThrow(() -> DevReferenceParser.validateAlias("clean_dwd_01"));
        Assertions.assertDoesNotThrow(() -> DevReferenceParser.validateAlias("n123456"));

        // 非法别名（纯数字开头、特殊字符、为空）
        Assertions.assertThrows(RuntimeException.class, () -> DevReferenceParser.validateAlias(""));
        Assertions.assertThrows(RuntimeException.class, () -> DevReferenceParser.validateAlias("123abc"));
        Assertions.assertThrows(RuntimeException.class, () -> DevReferenceParser.validateAlias("ods-node"));

        // 系统保留字禁止用作别名
        Assertions.assertThrows(RuntimeException.class, () -> DevReferenceParser.validateAlias("bizdate"));
        Assertions.assertThrows(RuntimeException.class, () -> DevReferenceParser.validateAlias("run_batch"));
        Assertions.assertThrows(RuntimeException.class, () -> DevReferenceParser.validateAlias("up"));
        Assertions.assertThrows(RuntimeException.class, () -> DevReferenceParser.validateAlias("start"));
        Assertions.assertThrows(RuntimeException.class, () -> DevReferenceParser.validateAlias("end"));
    }

    @Test
    public void testReferenceParser() {
        String sql = "SELECT * FROM ${up.extract_ods.result.table} WHERE id = ${up.filter_node.result.id} AND name = '${up.filter_node.result[0].name}'";

        List<DevReferenceParser.ParsedReference> refs = DevReferenceParser.extractReferences(sql);
        Assertions.assertEquals(3, refs.size());

        // 1. 表引用
        DevReferenceParser.ParsedReference ref1 = refs.get(0);
        Assertions.assertEquals("extract_ods", ref1.getAliasOrId());
        Assertions.assertEquals("result", ref1.getOutputName());
        Assertions.assertTrue(ref1.isTableSelector());

        // 2. 列标量引用
        DevReferenceParser.ParsedReference ref2 = refs.get(1);
        Assertions.assertEquals("filter_node", ref2.getAliasOrId());
        Assertions.assertEquals("id", ref2.getSelector());
        Assertions.assertNull(ref2.getRowIndex());

        // 3. 数组下标列引用
        DevReferenceParser.ParsedReference ref3 = refs.get(2);
        Assertions.assertEquals("filter_node", ref3.getAliasOrId());
        Assertions.assertEquals("name", ref3.getSelector());
        Assertions.assertEquals(Integer.valueOf(0), ref3.getRowIndex());
    }

    @Test
    public void testIncompleteReferenceThrows() {
        // 缺少选择器 ${up.node_a.result} 必须阻断执行
        String invalidSql = "SELECT * FROM ${up.extract_ods.result}";
        Assertions.assertThrows(RuntimeException.class, () -> DevReferenceParser.extractReferences(invalidSql));
    }

    @Test
    public void testEscapingPreserved() {
        // $${...} 转义必须完整保留为 ${...} 且不被当作上游引用
        String sql = "SELECT '$${up.literal.keep.table}' AS raw, id FROM ${up.extract_ods.result.table}";
        List<DevReferenceParser.ParsedReference> refs = DevReferenceParser.extractReferences(sql);
        Assertions.assertEquals(1, refs.size());
        Assertions.assertEquals("extract_ods", refs.get(0).getAliasOrId());

        // 替换后字面量还原
        Map<String, String> resolved = Map.of("${up.extract_ods.result.table}", "bdst_stg_1234567890ab");
        String finalSql = DevReferenceParser.resolvePlaceholders(sql, "20261022", "01", ref -> resolved.get(ref.getRaw()));
        Assertions.assertEquals("SELECT '${up.literal.keep.table}' AS raw, id FROM bdst_stg_1234567890ab", finalSql);
    }

    @Test
    public void testStagingTableName() {
        String stgName1 = DevStagingTables.stagingTableName("run_01", "extract_ods", "result", "token_a", 0);
        String stgName2 = DevStagingTables.stagingTableName("run_01", "extract_ods", "result", "token_a", 0);
        String stgName3 = DevStagingTables.stagingTableName("run_01", "clean_dwd", "result", "token_a", 0);
        String stgName4 = DevStagingTables.stagingTableName("run_01", "extract_ods", "result", "token_b", 0);
        String stgName5 = DevStagingTables.stagingTableName("run_01", "extract_ods", "result", "token_a", 1);

        // 命名符合规范：小写、以 bdst_stg_ 开头、长度为 21
        Assertions.assertTrue(stgName1.startsWith("bdst_stg_"));
        Assertions.assertEquals(stgName1.toLowerCase(), stgName1);
        Assertions.assertEquals(21, stgName1.length());

        // 同流程同别名同输出名称生成的 staging 表名幂等一致
        Assertions.assertEquals(stgName1, stgName2);

        // 不同别名生成的 staging 表名不同
        Assertions.assertNotEquals(stgName1, stgName3);

        // 同一 run 内重跑（新 execution_token、attemptNo 归零）必须得到新表名，避免旧执行体写进新表
        Assertions.assertNotEquals(stgName1, stgName4);
        // 同一 token 的多次尝试（重试）也各有独立表名
        Assertions.assertNotEquals(stgName1, stgName5);
    }

    @Test
    public void testColumnMetaExtraction() {
        ColumnMeta col1 = new ColumnMeta("order_id", "BIGINT", java.sql.Types.BIGINT);
        ColumnMeta col2 = new ColumnMeta("amount", "DECIMAL", java.sql.Types.DECIMAL);
        ColumnMeta col3 = new ColumnMeta("buyer_name", "VARCHAR", java.sql.Types.VARCHAR);

        Assertions.assertEquals("order_id", col1.getName());
        Assertions.assertEquals("BIGINT", col1.getType());
        Assertions.assertEquals(java.sql.Types.BIGINT, col1.getJdbcType());
    }

    @Test
    public void testImplicitEdgeCycleDetection() {
        // 画布显式连线：A -> B
        List<String> nodeIds = Arrays.asList("node_a", "node_b", "node_c");
        List<String[]> edges = new ArrayList<>();
        edges.add(new String[] { "node_a", "node_b" });

        // 无环，且 A 必须排在 B 前面
        DevFlowDag dag1 = DevFlowDag.of(nodeIds, edges);
        Assertions.assertFalse(dag1.hasCycle());
        List<String> order1 = dag1.getOrder();
        Assertions.assertTrue(order1.indexOf("node_a") < order1.indexOf("node_b"));

        // 节点 B 在脚本中写了 ${up.node_a.result.table}（隐式依赖 A -> B，与显式边同向，无环）
        edges.add(new String[] { "node_a", "node_b" });
        DevFlowDag dag2 = DevFlowDag.of(nodeIds, edges);
        Assertions.assertFalse(dag2.hasCycle());

        // 节点 A 却在脚本中引用了 ${up.node_b.result.col}（引入隐式边 B -> A，导致环 A <-> B）
        edges.add(new String[] { "node_b", "node_a" });
        DevFlowDag dagWithCycle = DevFlowDag.of(nodeIds, edges);
        Assertions.assertTrue(dagWithCycle.hasCycle());
        List<String> cycleNodes = dagWithCycle.cycleNodes();
        Assertions.assertTrue(cycleNodes.contains("node_a"));
        Assertions.assertTrue(cycleNodes.contains("node_b"));
    }

    @Test
    public void testInlineJsonExtractionAndFormatting() {
        // 模拟上游节点的 inline 输出
        List<Map<String, Object>> rows = new ArrayList<>();
        Map<String, Object> r1 = new HashMap<>();
        r1.put("id", 101);
        r1.put("name", "Alice");
        rows.add(r1);

        Map<String, Object> r2 = new HashMap<>();
        r2.put("id", 102);
        r2.put("name", "Bob's Store");
        rows.add(r2);

        String inlineJson = JSONUtil.toJsonStr(rows);
        JSONArray array = JSONUtil.parseArray(inlineJson);

        // 1. 首行标量取值
        JSONObject first = array.getJSONObject(0);
        Assertions.assertEquals(101, first.getInt("id"));
        Assertions.assertEquals("Alice", first.getStr("name"));

        // 2. 指定下标取值与 SQL 安全转义
        JSONObject second = array.getJSONObject(1);
        String nameWithQuote = second.getStr("name");
        String formatted = DevReferenceParser.formatSqlValue(nameWithQuote);
        Assertions.assertEquals("Bob''s Store", formatted);

        // 3. 完整 SQL 替换
        String template = "SELECT * FROM users WHERE id = ${up.u.result.id} AND name = '${up.u.result[1].name}'";
        String resolvedSql = DevReferenceParser.resolvePlaceholders(template, "20261022", "001", ref -> {
            if ("id".equals(ref.getSelector())) {
                return String.valueOf(first.getInt("id"));
            } else if ("name".equals(ref.getSelector())) {
                return DevReferenceParser.formatSqlValue(nameWithQuote);
            }
            return "";
        });
        Assertions.assertEquals("SELECT * FROM users WHERE id = 101 AND name = 'Bob''s Store'", resolvedSql);
    }

    @Test
    public void testScriptNodeCheck() {
        // 脚本类节点（pyspark / python / shell）允许跨数据源引用上游 table
        Assertions.assertTrue(DevNodeConstants.isScriptNode(DevNodeConstants.PYSPARK));
        Assertions.assertTrue(DevNodeConstants.isScriptNode(DevNodeConstants.PYTHON));
        Assertions.assertTrue(DevNodeConstants.isScriptNode(DevNodeConstants.SHELL));
        Assertions.assertTrue(DevNodeConstants.isScriptNode("pyspark"));
        Assertions.assertTrue(DevNodeConstants.isScriptNode("PySpark"));
        Assertions.assertTrue(DevNodeConstants.isScriptNode(" python "));

        // SQL 节点与同步节点不是脚本类节点
        Assertions.assertFalse(DevNodeConstants.isScriptNode(DevNodeConstants.HIVE));
        Assertions.assertFalse(DevNodeConstants.isScriptNode(DevNodeConstants.SPARKSQL));
        Assertions.assertFalse(DevNodeConstants.isScriptNode(DevNodeConstants.HIVEDDL));
        Assertions.assertFalse(DevNodeConstants.isScriptNode(DevNodeConstants.SYNC));
        Assertions.assertFalse(DevNodeConstants.isScriptNode(null));
        Assertions.assertFalse(DevNodeConstants.isScriptNode(""));
    }
}
