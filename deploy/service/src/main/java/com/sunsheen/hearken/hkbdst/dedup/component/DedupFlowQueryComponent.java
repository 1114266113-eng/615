package com.sunsheen.hearken.hkbdst.dedup.component;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.dedup.service.DedupFlowService;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * 数据去重流程列表查询构件。
 *
 * <p>供「大数据资源管理系统 / 数据清洗 / 数据去重」规则列表展示已保存的流程。
 * 请求方式 POST /data/DedupFlowQuery.json
 */
@Service("DedupFlowQueryComponent")
@BixComponentPackage(dirname = "hkbdst/dedup", type = "SYSTEM")
public class DedupFlowQueryComponent extends ABaseComponent {

    @Autowired
    private DedupFlowService dedupFlowService;

    @Override
    @WebRemote(paramsType = {"json"})
    @Component(name = "DedupFlowQueryComponent", memo = "查询数据去重流程列表", type = "data")
    @Params({})
    @Returns({
        @ReturnItem(type = "java.util.List", name = "result", comment = "去重流程列表")
    })
    public Object run(Map param) {
        List<Map<String, Object>> flows = dedupFlowService.list();
        return flows;
    }
}
