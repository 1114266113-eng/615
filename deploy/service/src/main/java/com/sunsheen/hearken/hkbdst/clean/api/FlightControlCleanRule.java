package com.sunsheen.hearken.hkbdst.clean.api;

import java.util.List;
import java.util.Map;

/**
 * 复杂清洗规则接口。
 *
 * <p>上传的规则 jar 需要提供一个实现类实现本接口，并在
 * {@code META-INF/clean-rule.properties} 中通过 {@code implClass} 声明实现类。
 * 平台读取 flight_control_data 的记录后传入，jar 只负责清洗（去重、格式转换、
 * 异常数据检测等），数据读写由平台统一处理。
 */
public interface FlightControlCleanRule {

    /**
     * 清洗 flight_control_data 数据。
     *
     * @param rows 原始记录，列名小写，值为 JDBC 读取到的基础类型
     * @return 清洗后的记录
     */
    List<Map<String, Object>> clean(List<Map<String, Object>> rows);

    /**
     * 带参数的清洗（支持在流程画布中暴露规则参数，如相似度阈值、日期格式、检测字段）。
     * 默认忽略参数，等同 {@link #clean(List)}；需要参数化的规则可重写此方法。
     *
     * @param rows   原始记录
     * @param params 流程节点上配置的规则参数
     * @return 清洗后的记录
     */
    default List<Map<String, Object>> clean(List<Map<String, Object>> rows, Map<String, Object> params) {
        return clean(rows);
    }
}
