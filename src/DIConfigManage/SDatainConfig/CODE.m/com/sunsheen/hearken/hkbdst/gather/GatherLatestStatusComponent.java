package com.sunsheen.hearken.hkbdst.gather;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

/**
 * 按资料集ID查询「最近一次采集任务」是否成功。
 *
 * <p>取数链路：bdst_in_db_config（采集任务，rescatalog_id → IN_DB_CONFIG_ID）
 * → bdst_in_config_record（采集记录，BDST_IN_CONFIG_ID → SUCCESS_DATA_COUNT），
 * 按采集记录 DATE_TIME 倒序取最近一条；其 SUCCESS_DATA_COUNT &gt; 0 判定成功返回 true，
 * 其余情况（无采集任务、无采集记录、最近一次成功条数 &lt;= 0）一律返回 false。
 *
 * <p><b>两种调用形态</b>，互相独立、完全向后兼容：
 * <ul>
 *   <li>传 {@code rescatalog_id}（String）：返回 {@code Boolean}，原有单接口不变</li>
 *   <li>传 {@code rescatalog_ids}（List&lt;String&gt;）：返回 {@code LinkedHashMap&lt;String, Boolean&gt;}，
 *       每个输入ID都有一条结果，保持入参顺序；不存在或无记录的ID也置 {@code false} 并保留在 Map 中</li>
 * </ul>
 * 批量查询复用现有单条 SQL（StructuredGather.selectLatestRecordSuccess），Java 层循环调用，
 * 对 DM 窗口函数/批量 IN 语法零风险；批量通常规模有限，性能可接受。
 */
@Service("GatherLatestStatusComponent")
@BixComponentPackage(dirname = "hkbdst/gather", type = "SYSTEM")
public class GatherLatestStatusComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Override
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "GatherLatestStatusComponent", memo = "按资料集ID查询最近一次采集是否成功", type = "data")
    @Params({
            @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID（单ID调用，返回 Boolean）"),
            @ParamItem(type = "java.util.List", name = "rescatalog_ids", comment = "资料集ID列表（批量调用，返回 Map<ID,Boolean>；两者同时存在时以 rescatalog_ids 为准）")
    })
    @Returns({
            @ReturnItem(type = "java.lang.Boolean", name = "single", comment = "单ID：最近一次采集成功 true / 否则 false"),
            @ReturnItem(type = "java.util.Map", name = "batch", comment = "批量ID：每个资料集ID → true/false 的映射，保持入参顺序")
    })
    public Object run(Map param) {
        List<String> ids = asStringList(param.get("rescatalog_ids"));
        if (!ids.isEmpty()) {
            return queryBatch(ids);
        }
        String rescatalogId = str(param.get("rescatalog_id"));
        if (rescatalogId.isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id / rescatalog_ids 至少传一个");
        }
        return querySingle(rescatalogId);
    }

    /** 单 ID 查询：直接走单条 SQL */
    private Boolean querySingle(String rescatalogId) {
        List<Map<String, Object>> list = executeSingleSql(rescatalogId);
        if (list == null || list.isEmpty()) {
            return Boolean.FALSE;
        }
        return parseLong(pickIgnoreCase(list.get(0), "success_data_count")) > 0;
    }

    /** 批量查询：逐个调单条 SQL，每个入参ID都有返回项（无记录也返回 false 并保留在 Map 中） */
    private Map<String, Boolean> queryBatch(List<String> ids) {
        Map<String, Boolean> result = new LinkedHashMap<>();
        for (String id : ids) {
            String cleanId = str(id);
            if (cleanId.isEmpty()) {
                result.put("", Boolean.FALSE);
                continue;
            }
            result.put(cleanId, querySingle(cleanId));
        }
        return result;
    }

    private List<Map<String, Object>> executeSingleSql(String rescatalogId) {
        Map<String, Object> query = new HashMap<>();
        query.put("rescatalog_id", rescatalogId);
        query.put("dataId", "StructuredGather.selectLatestRecordSuccess");
        return (List<Map<String, Object>>) queryDataForList.run(query);
    }

    /** 达梦驱动对查询列返回的键名大小写不稳定，按忽略大小写取值 */
    private Object pickIgnoreCase(Map<String, Object> row, String key) {
        if (row == null) {
            return null;
        }
        Object direct = row.get(key);
        if (direct != null) {
            return direct;
        }
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private long parseLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.parseLong(value.toString().trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    /**
     * 把多种形态归一为 List<String>：null → []；空字符串 → []；
     * 单个非空字符串 → [id]；List/数组 → 逐个 str 过滤空白；逗号分隔字符串（"a,b,c"）→ split 后过滤。
     */
    private List<String> asStringList(Object value) {
        List<String> out = new ArrayList<>();
        if (value == null) {
            return out;
        }
        if (value instanceof String s) {
            String trimmed = s.trim();
            if (trimmed.isEmpty()) {
                return out;
            }
            if (trimmed.contains(",")) {
                for (String part : trimmed.split(",")) {
                    String p = part.trim();
                    if (!p.isEmpty()) {
                        out.add(p);
                    }
                }
                return out;
            }
            out.add(trimmed);
            return out;
        }
        if (value instanceof String[] arr) {
            for (String s : arr) {
                String p = str(s);
                if (!p.isEmpty()) {
                    out.add(p);
                }
            }
            return out;
        }
        if (value instanceof List<?> list) {
            for (Object item : list) {
                String p = str(item);
                if (!p.isEmpty()) {
                    out.add(p);
                }
            }
            return out;
        }
        if (value instanceof Object[] arr) {
            for (Object item : arr) {
                String p = str(item);
                if (!p.isEmpty()) {
                    out.add(p);
                }
            }
            return out;
        }
        // 兜底：尝试 Arrays.asList 后的 String 化
        try {
            for (Object item : Arrays.asList(value)) {
                String p = str(item);
                if (!p.isEmpty()) {
                    out.add(p);
                }
            }
        } catch (Exception ignore) {
            // 放弃
        }
        // 去重并保持入参顺序：批量场景重复ID没有业务意义，还能省调用次数
        return new ArrayList<>(new LinkedHashSet<>(out));
    }

    private String str(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }
}
