package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 离线开发数据端口封装：把平台通用件 {@code SaveDataComponent} / {@code QueryDataForListComponent}
 * 收敛到一处，构件与执行引擎都通过它按 dataId 读写 {@code .dix}。
 *
 * <p>只做「取数 / 落库」这一件事，不掺业务判断：参数里的 {@code dataId} 由本类补齐，
 * 调用方只关心业务字段与映射标签。
 */
@Service("DevDataPort")
public class DevDataPort {

    private static final Logger logger = LoggerFactory.getLogger(DevDataPort.class);

    @Autowired
    @Qualifier("SaveDataComponent")
    private IDataPort saveData;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    private IDataPort queryDataForList;

    /**
     * 按 dataId 查询列表。
     *
     * <p>平台在进程内调用时直接返回列表，包成统一响应体（{@code {code,status,data}}）时自动解包，
     * 两种形态都能吃，避免调用方各自判断。
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> select(String dataId, Map<String, Object> param) {
        Map<String, Object> merged = new HashMap<>();
        if (param != null) {
            merged.putAll(param);
        }
        merged.put("dataId", dataId);
        Object result = queryDataForList.run(merged);
        if (result instanceof Map) {
            result = ((Map<String, Object>) result).get("data");
        }
        List<Map<String, Object>> rows = DevValues.asMapList(result);
        logger.debug("离线开发取数：dataId={}，条件={}，行数={}", dataId, merged, rows.size());
        return rows;
    }

    /** 按 dataId 查询单行：查不到返回空 Map（调用方用 isEmpty() 判存在） */
    public Map<String, Object> selectOne(String dataId, Map<String, Object> param) {
        List<Map<String, Object>> rows = select(dataId, param);
        return rows.isEmpty() ? DevValues.emptyMap() : rows.get(0);
    }

    /** 单键等值查询（最常用的形态：按主键取一行） */
    public Map<String, Object> selectById(String dataId, String key, Object value) {
        Map<String, Object> param = new HashMap<>();
        param.put(key, value);
        return selectOne(dataId, param);
    }

    /** 单键等值查询列表 */
    public List<Map<String, Object>> selectListById(String dataId, String key, Object value) {
        Map<String, Object> param = new HashMap<>();
        param.put(key, value);
        return select(dataId, param);
    }

    /** 取 COUNT 类查询的计数（查不到按 0） */
    public int count(String dataId, Map<String, Object> param, String countKey) {
        Map<String, Object> row = selectOne(dataId, param);
        return DevValues.intValue(row.get(countKey), 0);
    }

    /**
     * 按 dataId 落库：data 可以是单条 Map，也可以是 List&lt;Map&gt;（批量），返回受影响行数。
     *
     * <p>调用方（节点终态 CAS）需要知道「到底改了几行」，所以返回值要经得起两种形态：
     * 平台直接返回数字时直接用；包成统一响应体（{@code {code,status,data}}）时按常见键名解包。
     * 解不出数字时返回 {@code -1}（表示「未知」），不能当成 0，否则会把成功的写入误判为失败。
     */
    public int save(String dataId, Object data) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", dataId);
        param.put("data", data);
        Object result = saveData.run(param);
        Integer affected = asAffectedRows(result);
        return affected == null ? -1 : affected;
    }

    /** 从平台返回值里取受影响行数：数字 / 统一响应体里的 data、count、rows 等，取不到返回 null */
    private Integer asAffectedRows(Object result) {
        if (result instanceof Number) {
            return ((Number) result).intValue();
        }
        if (result instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) result;
            String[] keys = { "data", "count", "rows", "affectedRows", "affected_rows", "updateCount", "update_count" };
            for (String key : keys) {
                Object value = map.get(key);
                if (value instanceof Number) {
                    return ((Number) value).intValue();
                }
                if (value instanceof Map) {
                    Integer nested = asAffectedRows(value);
                    if (nested != null) {
                        return nested;
                    }
                }
            }
        }
        return null;
    }

    /** 批量落库（返回写入条数，便于构件回报计数） */
    public int saveList(String dataId, List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) {
            return 0;
        }
        save(dataId, rows);
        return rows.size();
    }
}
