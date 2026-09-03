package com.sunsheen.hearken.hkbdst.cleaning.component;

import com.sunsheen.hearken.hkbdst.cleaning.config.RuleType;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 清洗规则元数据：返回支持的规则类型及其参数定义，供前端动态渲染规则配置表单。 
 *
 * 无需请求参数。返回结构：
 * <pre>{@code
 * {
 *   "categories": [ {"code":"condition_filter","label":"条件过滤","order":1}, ... ],
 *   "rule_types":  [ {"code":"filter","label":"条件过滤","category":"condition_filter",
 *                     "memo":"...","params":[ {"name":"mode","label":"过滤模式","type":"enum",
 *                     "required":true,"default":"discard","enum_values":["discard","keep"]} ]} ]
 * }
 * }</pre>
 *
 * <pre>{@code POST /sunsheen_system/service/json/CleanRuleMeta.json }</pre>
 */
@Service("CleanRuleMetaComponent")
@BixComponentPackage(dirname = "hkbdst/clean", type = "SYSTEM")
public class CleanRuleMetaComponent extends ABaseComponent {

    @Override
    @WebRemote(paramsType = {"json", "data"})
    @Component(name = "CleanRuleMetaComponent", memo = "查询清洗规则类型元数据", type = "data")
    // ABaseComponent 构造函数强制要求声明 @Params（Returns 才是可选的），
    // 本接口无入参，因此声明为空数组表示「不接受任何参数」。
    @Params({})
    @Returns({
            @ReturnItem(type = "java.util.Map", name = "result", comment = "规则类型与参数定义")
    })
    public Object run(Map param) {
        List<Map<String, Object>> categories = new ArrayList<Map<String, Object>>();
        for (RuleType.Category category : RuleType.Category.values()) {
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("code", category.getCode());
            item.put("label", category.getLabel());
            item.put("order", category.getOrder());
            categories.add(item);
        }

        List<Map<String, Object>> ruleTypes = new ArrayList<Map<String, Object>>();
        for (RuleType type : RuleType.values()) {
            ruleTypes.add(type.toMeta());
        }

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("categories", categories);
        result.put("rule_types", ruleTypes);
        return result;
    }
}
